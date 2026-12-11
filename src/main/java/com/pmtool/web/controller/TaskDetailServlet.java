package com.pmtool.web.controller;

import com.pmtool.model.Priority;
import com.pmtool.model.Task;
import com.pmtool.model.TaskStatus;
import com.pmtool.model.User;
import com.pmtool.service.TaskService;
import com.pmtool.web.servlet.HttpServlet;
import com.pmtool.web.servlet.HttpServletRequest;
import com.pmtool.web.servlet.HttpServletResponse;
import com.pmtool.web.util.JsonUtil;

import java.sql.Timestamp;
import java.util.Map;

public class TaskDetailServlet extends HttpServlet {

    private final TaskService taskService;

    public TaskDetailServlet(TaskService taskService) {
        this.taskService = taskService;
    }

    private Long parseId(HttpServletRequest req) {
        return Long.parseLong(req.getPathParameter("id"));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Long id = parseId(req);
        Task task = taskService.getTaskById(id);
        resp.sendJson(200, task.toMap());
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = req.getCurrentUser();
        Long id = parseId(req);
        Task existing = taskService.getTaskById(id);

        Map<String, Object> body = JsonUtil.parseJsonObject(req.getBody());
        Task task = new Task();
        task.setTitle(body.containsKey("title") ? (String) body.get("title") : existing.getTitle());
        task.setDescription(body.containsKey("description") ? (String) body.get("description") : existing.getDescription());

        Object pVal = body.get("projectId");
        task.setProjectId(pVal instanceof Number n ? n.longValue() : existing.getProjectId());

        if (body.containsKey("assigneeId")) {
            Object aVal = body.get("assigneeId");
            task.setAssigneeId(aVal instanceof Number n ? n.longValue() : null);
        } else {
            task.setAssigneeId(existing.getAssigneeId());
        }

        if (body.containsKey("milestoneId")) {
            Object mVal = body.get("milestoneId");
            task.setMilestoneId(mVal instanceof Number n ? n.longValue() : null);
        } else {
            task.setMilestoneId(existing.getMilestoneId());
        }

        String stStr = (String) body.get("status");
        task.setStatus(stStr != null && !stStr.isBlank() ? TaskStatus.valueOf(stStr) : existing.getStatus());

        String prioStr = (String) body.get("priority");
        task.setPriority(prioStr != null && !prioStr.isBlank() ? Priority.valueOf(prioStr) : existing.getPriority());

        Object estVal = body.get("estimatedHours");
        task.setEstimatedHours(estVal instanceof Number n ? n.doubleValue() : existing.getEstimatedHours());

        if (body.containsKey("dueDate")) {
            String dueStr = (String) body.get("dueDate");
            if (dueStr != null && !dueStr.isBlank()) {
                task.setDueDate(dueStr.length() == 10
                        ? Timestamp.valueOf(dueStr + " 23:59:59")
                        : Timestamp.valueOf(dueStr.replace("T", " ")));
            } else {
                task.setDueDate(null);
            }
        } else {
            task.setDueDate(existing.getDueDate());
        }

        Task updated = taskService.updateTask(id, task, user != null ? user.getId() : null);
        resp.sendJson(200, updated.toMap());
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = req.getCurrentUser();
        if (user == null || !user.getRole().canAssignTasks()) {
            resp.sendError(403, "You do not have permission to delete tasks");
            return;
        }
        Long id = parseId(req);
        taskService.deleteTask(id, user.getId());
        resp.sendJson(200, Map.of("message", "Task deleted successfully"));
    }
}
