# Relational algebra (same as Chapter 6 of the report)

## Q1 Open tasks of project 5
τ due_date ( π task_id, title, priority, status, due_date ( σ project_id = 5 ∧ (status = 'TODO' ∨ status = 'IN_PROGRESS') (TASK) ) )

## Q3 Blocked tasks
TODO ← σ status = 'TODO' (ρ T (TASK));  PEND ← σ status ≠ 'DONE' (ρ P (TASK))
π T.task_id, T.title, P.task_id, P.title, P.status ( (TODO ⋈ T.task_id = D.dependent_task_id ρ D (TASK_DEPENDENCY)) ⋈ D.prerequisite_task_id = P.task_id PEND )

## Q4 Fully completed projects
A ← π project_id (TASK);  B ← π project_id (σ status ≠ 'DONE' (TASK))
π project_id, project_name (PROJECT ⋈ (A − B))

## Q10 Volunteers on Urgent tasks
π volunteer_id, full_name (VOLUNTEER ⋈ TASK_ASSIGNMENT ⋈ TASK_LABEL ⋈ σ label_name = 'Urgent' (LABEL))

## Q6 Team workload
R ← team_id, team_name γ COUNT(task_id) → tasks, SUM(estimated_hours) → total_hours (TEAM ⋈ TASK)
π team_id, team_name, tasks, total_hours (σ tasks ≥ 4 (R))
