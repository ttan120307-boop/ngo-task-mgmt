SET NAMES utf8mb4;
-- =====================================================================
-- 11_queries.sql -- the twelve queries shown in Chapter 7 of the report.
-- Run after ngo_full_schema_and_data.sql. Q1-Q5 are the Topic 6 queries.
-- Relational algebra for Q1, Q3, Q4, Q6, Q10: see 13_relational_algebra.md.
-- =====================================================================
USE ngo_task_mgmt;
-- Q1. What are the open tasks of project 5, ordered by due date?
SELECT t.task_id, t.title, t.priority, t.status, t.due_date
FROM TASK t
WHERE t.project_id = 5 AND t.status IN ('TODO', 'IN_PROGRESS')
ORDER BY t.due_date, t.task_id;
-- Q2. For each volunteer, how many open tasks are assigned and how many are overdue?
SELECT v.volunteer_id, v.full_name,
       COUNT(t.task_id) AS open_tasks,
       COALESCE(SUM(CASE WHEN t.due_date < CURRENT_DATE THEN 1 ELSE 0 END), 0) AS overdue_tasks
FROM VOLUNTEER v
LEFT JOIN TASK_ASSIGNMENT a ON a.volunteer_id = v.volunteer_id
LEFT JOIN TASK t ON t.task_id = a.task_id AND t.status IN ('TODO', 'IN_PROGRESS')
GROUP BY v.volunteer_id, v.full_name
ORDER BY overdue_tasks DESC, open_tasks DESC, v.volunteer_id;
-- Q3. Which tasks cannot start because a prerequisite task is not finished?
SELECT t.task_id, t.title, p.task_id AS blocking_task, p.title AS blocking_title, p.status AS blocking_status
FROM TASK t
JOIN TASK_DEPENDENCY d ON d.dependent_task_id = t.task_id
JOIN TASK p ON p.task_id = d.prerequisite_task_id
WHERE t.status = 'TODO' AND p.status <> 'DONE'
ORDER BY t.task_id, p.task_id;
-- Q4. Which projects have every one of their tasks completed?
SELECT pr.project_id, pr.project_name
FROM PROJECT pr
WHERE EXISTS (SELECT 1 FROM TASK t WHERE t.project_id = pr.project_id)
  AND NOT EXISTS (SELECT 1 FROM TASK t WHERE t.project_id = pr.project_id AND t.status <> 'DONE');
-- Q5. Who commented on tasks of the largest number of different projects?
SELECT v.volunteer_id, v.full_name, COUNT(DISTINCT t.project_id) AS projects_commented
FROM TASK_COMMENT c
JOIN TASK t ON t.task_id = c.task_id
JOIN VOLUNTEER v ON v.volunteer_id = c.volunteer_id
GROUP BY v.volunteer_id, v.full_name
HAVING COUNT(DISTINCT t.project_id) = (
    SELECT MAX(n) FROM (
        SELECT COUNT(DISTINCT t2.project_id) AS n
        FROM TASK_COMMENT c2 JOIN TASK t2 ON t2.task_id = c2.task_id
        GROUP BY c2.volunteer_id) AS counts);
-- Q6. Which teams have at least four tasks, and what is their total estimated effort?
SELECT tm.team_id, tm.team_name, COUNT(*) AS tasks, SUM(t.estimated_hours) AS total_hours
FROM TEAM tm JOIN TASK t ON t.team_id = tm.team_id
GROUP BY tm.team_id, tm.team_name
HAVING COUNT(*) >= 4
ORDER BY total_hours DESC;
-- Q7. Which tasks have at least one comment with an attachment?
SELECT t.task_id, t.title
FROM TASK t
WHERE EXISTS (SELECT 1 FROM ATTACHMENT a WHERE a.task_id = t.task_id)
ORDER BY t.task_id;
-- Q8. Which volunteers own a project or currently lead a team, and why?
SELECT v.volunteer_id, v.full_name, 'Project owner' AS reason
FROM VOLUNTEER v JOIN PROJECT p ON p.owner_id = v.volunteer_id
UNION
SELECT v.volunteer_id, v.full_name, 'Team leader'
FROM VOLUNTEER v
JOIN MEMBERSHIP m ON m.volunteer_id = v.volunteer_id AND m.left_date IS NULL
JOIN TEAM_ROLE r ON r.team_role_id = m.team_role_id AND r.role_name = 'Leader'
ORDER BY volunteer_id, reason;
-- Q9. How far has each project progressed? (view)
CREATE OR REPLACE VIEW v_project_progress AS
SELECT pr.project_id, pr.project_name, pr.due_date,
       COUNT(t.task_id) AS total_tasks,
       COALESCE(SUM(t.status = 'DONE'), 0) AS done_tasks,
       ROUND(100 * COALESCE(SUM(t.status = 'DONE'), 0) / NULLIF(COUNT(t.task_id), 0), 1) AS percent_done
FROM PROJECT pr LEFT JOIN TASK t ON t.project_id = pr.project_id
GROUP BY pr.project_id, pr.project_name, pr.due_date;
SELECT * FROM v_project_progress ORDER BY percent_done DESC, project_id;
-- Q10. Which volunteers are assigned to at least one task labelled 'Urgent'?
SELECT v.volunteer_id, v.full_name
FROM VOLUNTEER v
WHERE v.volunteer_id IN (
    SELECT a.volunteer_id FROM TASK_ASSIGNMENT a
    WHERE a.task_id IN (SELECT tl.task_id FROM TASK_LABEL tl
                        JOIN LABEL l ON l.label_id = tl.label_id
                        WHERE l.label_name = 'Urgent'))
ORDER BY v.volunteer_id;
-- Q11. Which open tasks are overdue, with project, owner and team?
SELECT t.task_id, t.title, pr.project_name, o.full_name AS project_owner, tm.team_name,
       t.due_date, DATEDIFF(CURRENT_DATE, t.due_date) AS days_overdue
FROM TASK t
JOIN PROJECT pr ON pr.project_id = t.project_id
JOIN VOLUNTEER o ON o.volunteer_id = pr.owner_id
JOIN TEAM tm ON tm.team_id = t.team_id
WHERE t.status IN ('TODO', 'IN_PROGRESS') AND t.due_date < CURRENT_DATE
ORDER BY days_overdue DESC;
-- Q12. Which labels are not used by any task?
SELECT l.label_id, l.label_name
FROM LABEL l LEFT JOIN TASK_LABEL tl ON tl.label_id = l.label_id
WHERE tl.task_id IS NULL;
