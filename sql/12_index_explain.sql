SET NAMES utf8mb4;
-- =====================================================================
-- 12_index_explain.sql -- the index idx_task_project_status (project_id, status, due_date)
-- and the query it is meant to help: Q1 of 11_queries.sql
--   "Every open task of one project, ordered by due date."
-- Run after ngo_full_schema_and_data.sql. Copy the EXPLAIN output into the report.
-- With only 55 sample rows the optimizer may still prefer a table scan; the test below FORCEs the
-- two alternatives so that the difference in the plan is visible. (Do not expect the row counts
-- to be large: what matters is the column "Extra".)
-- =====================================================================
USE ngo_task_mgmt;

-- The index cannot be dropped (a foreign key relies on it: error 1553), so it is made invisible.
ALTER TABLE TASK ALTER INDEX idx_task_project_status INVISIBLE;
EXPLAIN SELECT task_id, title, due_date FROM TASK
WHERE project_id = 5 AND status IN ('TODO', 'IN_PROGRESS') ORDER BY due_date;

ALTER TABLE TASK ALTER INDEX idx_task_project_status VISIBLE;
EXPLAIN SELECT task_id, title, due_date FROM TASK
WHERE project_id = 5 AND status IN ('TODO', 'IN_PROGRESS') ORDER BY due_date;

EXPLAIN SELECT task_id, title, due_date FROM TASK
WHERE project_id = 5 AND status = 'TODO' ORDER BY due_date;
