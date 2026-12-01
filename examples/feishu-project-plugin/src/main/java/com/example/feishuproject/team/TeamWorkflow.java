package com.example.feishuproject.team;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.feishuproject.team.TeamAccess.Actor;
import com.example.feishuproject.team.TeamAccess.Scope;

/** 业务状态写入真实数据库。本机和试点使用同一份 SQL，角色来源由 TeamAccess 决定。 */
@Service
@ConditionalOnProperty(name = "team.enabled", havingValue = "true")
class TeamWorkflow {
    private static final String SCOPE = "project_key = :project AND type_key = :type AND item_id = :item";
    private static final String VISIBLE = " AND (author_key = :actor OR (:reviewer = TRUE AND state <> 'DRAFT'))";
    private static final String FIELDS = """
            id, author_key, work_date, minutes, summary, state, submitted_at,
            reviewer_key, review_note, reviewed_at
            """;

    record Worklog(UUID id, String author, LocalDate workDate, int minutes, String summary, String state,
                   OffsetDateTime submittedAt, String reviewer, String reviewNote, OffsetDateTime reviewedAt) {}
    record Contribution(String author, long approvedEntries, long approvedMinutes, BigDecimal score) {}

    private final JdbcClient jdbc;
    private final Scope scope;

    TeamWorkflow(JdbcClient jdbc, TeamAccess access) {
        this.jdbc = jdbc;
        this.scope = access.scope();
    }

    Worklog create(Actor actor, UUID id, LocalDate date, int minutes, String summary) {
        if (actor.reviewer()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前审核人身份无法登记工时");
        }
        String text = summary.strip();
        try {
            query("""
                    INSERT INTO team_worklog
                    (id, project_key, type_key, item_id, author_key, work_date, minutes, summary, state)
                    VALUES (:id, :project, :type, :item, :actor, :date, :minutes, :summary, 'DRAFT')
                    """)
                    .param("id", id).param("actor", actor.key()).param("date", date)
                    .param("minutes", minutes).param("summary", text).update();
        } catch (DuplicateKeyException duplicate) {
            // 相同提交键 + 相同作者和内容可以安全重试，其他重复键返回冲突。
            if (find(actor, id).filter(row -> row.workDate().equals(date)
                    && row.minutes() == minutes && row.summary().equals(text)).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "登记键已使用，请核对后重新登记");
            }
        }
        return find(actor, id).orElseThrow();
    }

    Worklog submit(Actor actor, UUID id) {
        if (actor.reviewer()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有填报人能提交自己的草稿");
        }
        requireVisible(actor, id);
        // 数据库按预期状态做条件更新。并发提交只有一次能改变状态。
        int changed = query("UPDATE team_worklog SET state = 'SUBMITTED', submitted_at = CURRENT_TIMESTAMP"
                + " WHERE " + SCOPE + " AND id = :id AND author_key = :actor AND state = 'DRAFT'")
                .param("id", id).param("actor", actor.key()).update();
        rejectConflict(changed);
        return requireVisible(actor, id);
    }

    Worklog review(Actor actor, UUID id, boolean approved, String note) {
        if (!actor.reviewer()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "该操作需要试点审核人");
        }
        requireVisible(actor, id);
        // 决策、审核人、理由和时间在同一条 SQL 中写入，避免记录只改了一半。
        int changed = query("UPDATE team_worklog SET state = :decision, reviewer_key = :actor,"
                + " review_note = :note, reviewed_at = CURRENT_TIMESTAMP WHERE " + SCOPE
                + " AND id = :id AND state = 'SUBMITTED' AND author_key <> :actor")
                .param("id", id).param("actor", actor.key()).param("note", note.strip())
                .param("decision", approved ? "APPROVED" : "REJECTED").update();
        rejectConflict(changed);
        return requireVisible(actor, id);
    }

    List<Worklog> list(Actor actor, LocalDate from, LocalDate to) {
        return period("SELECT " + FIELDS + " FROM team_worklog WHERE " + SCOPE
                        + VISIBLE + " AND work_date BETWEEN :from AND :to ORDER BY work_date DESC, id",
                actor, from, to).query(TeamWorkflow::mapRow).list();
    }

    List<Contribution> contributions(Actor actor, LocalDate from, LocalDate to) {
        return period("SELECT author_key, COUNT(*) AS entries, SUM(minutes) AS minutes"
                        + " FROM team_worklog WHERE " + SCOPE + VISIBLE
                        + " AND state = 'APPROVED' AND work_date BETWEEN :from AND :to"
                        + " GROUP BY author_key ORDER BY author_key", actor, from, to)
                .query((row, index) -> {
                    long entries = row.getLong("entries");
                    long minutes = row.getLong("minutes");
                    // 演练计分：每条批准记录 1 分，每小时 0.1 分，最终四舍五入到两位小数。
                    BigDecimal score = BigDecimal.valueOf(entries).add(BigDecimal.valueOf(minutes)
                            .divide(BigDecimal.valueOf(600), 2, java.math.RoundingMode.HALF_UP));
                    return new Contribution(row.getString("author_key"), entries, minutes, score);
                }).list();
    }

    private JdbcClient.StatementSpec query(String sql) {
        return jdbc.sql(sql).param("project", scope.projectKey())
                .param("type", scope.typeKey()).param("item", scope.itemId());
    }

    private JdbcClient.StatementSpec period(String sql, Actor actor, LocalDate from, LocalDate to) {
        long days = ChronoUnit.DAYS.between(from, to);
        if (from.getYear() < 1 || to.getYear() > 9999 || days < 0 || days > 365) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择正序且不超过 366 天的日期区间");
        }
        return query(sql).param("actor", actor.key()).param("reviewer", actor.reviewer())
                .param("from", from).param("to", to);
    }

    private java.util.Optional<Worklog> find(Actor actor, UUID id) {
        return query("SELECT " + FIELDS + " FROM team_worklog WHERE " + SCOPE + VISIBLE + " AND id = :id")
                .param("actor", actor.key()).param("reviewer", actor.reviewer()).param("id", id)
                .query(TeamWorkflow::mapRow).optional();
    }

    private Worklog requireVisible(Actor actor, UUID id) {
        return find(actor, id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "当前范围内找不到该工时记录"));
    }

    private static void rejectConflict(int changed) {
        if (changed != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "记录状态已变化，请刷新后核对");
        }
    }

    private static Worklog mapRow(ResultSet row, int index) throws SQLException {
        return new Worklog(row.getObject("id", UUID.class), row.getString("author_key"),
                row.getObject("work_date", LocalDate.class), row.getInt("minutes"),
                row.getString("summary"), row.getString("state"),
                row.getObject("submitted_at", OffsetDateTime.class), row.getString("reviewer_key"),
                row.getString("review_note"), row.getObject("reviewed_at", OffsetDateTime.class));
    }
}
