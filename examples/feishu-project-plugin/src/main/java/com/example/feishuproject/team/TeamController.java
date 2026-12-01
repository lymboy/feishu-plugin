package com.example.feishuproject.team;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** REST 合约。工作项范围从部署配置取，操作者从会话取，工时和理由才由前端提交。 */
@RestController
@RequestMapping("/api/team")
@ConditionalOnProperty(name = "team.enabled", havingValue = "true")
class TeamController {
    record Target(String projectKey, String typeKey, String itemId) {}
    record Context(Target scope, TeamAccess.Actor actor) {}
    record Create(@NotNull UUID id, @NotNull LocalDate workDate,
                  @NotNull @Min(1) @Max(1440) Integer minutes, @NotBlank @Size(max = 300) String summary) {}
    record Review(@NotNull Boolean approved, @NotBlank @Size(max = 300) String note) {}
    record Board(List<TeamWorkflow.Worklog> worklogs, List<TeamWorkflow.Contribution> contributions) {}

    private final TeamAccess access;
    private final TeamWorkflow workflow;

    TeamController(TeamAccess access, TeamWorkflow workflow) {
        this.access = access;
        this.workflow = workflow;
    }

    @GetMapping("/context")
    Context context(HttpServletRequest request) {
        var target = access.scope();
        // 在 JSON 中传字符串，避免 Java long 进入 JavaScript 后丢失精度。
        return new Context(new Target(target.projectKey(), target.typeKey(), Long.toString(target.itemId())),
                access.actor(request));
    }

    @GetMapping("/board")
    @Transactional(readOnly = true, isolation = Isolation.SERIALIZABLE)
    public Board board(HttpServletRequest request,
                @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        var actor = access.actor(request);
        return new Board(workflow.list(actor, from, to), workflow.contributions(actor, from, to));
    }

    @PostMapping("/worklogs")
    TeamWorkflow.Worklog create(HttpServletRequest request, @RequestBody @Valid Create input) {
        if (input.workDate().getYear() < 1 || input.workDate().getYear() > 9999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "工作日期年份须在 1 至 9999 之间");
        }
        return workflow.create(access.actor(request), input.id(), input.workDate(), input.minutes(), input.summary());
    }

    @PostMapping("/worklogs/{id}/submit")
    TeamWorkflow.Worklog submit(HttpServletRequest request, @PathVariable("id") UUID id) {
        return workflow.submit(access.actor(request), id);
    }

    @PostMapping("/worklogs/{id}/review")
    TeamWorkflow.Worklog review(HttpServletRequest request, @PathVariable("id") UUID id,
                                @RequestBody @Valid Review input) {
        return workflow.review(access.actor(request), id, input.approved(), input.note());
    }

    // 示例只返回自己声明的业务提示，不把 SQL、凭证或堆栈返回给前端。
    @ExceptionHandler(ResponseStatusException.class)
    org.springframework.http.ResponseEntity<java.util.Map<String, String>> businessError(ResponseStatusException error) {
        return org.springframework.http.ResponseEntity.status(error.getStatusCode())
                .body(java.util.Map.of("message", java.util.Objects.requireNonNullElse(error.getReason(), "业务请求失败")));
    }
}
