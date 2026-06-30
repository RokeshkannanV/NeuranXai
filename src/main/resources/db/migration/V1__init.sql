CREATE TABLE projects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(1000),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    status VARCHAR(20) NOT NULL DEFAULT 'TODO',
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    due_date DATE,
    project_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_tasks_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Supports the list endpoint's common filter (status) combined with the default sort (due_date)
CREATE INDEX idx_tasks_status_due_date ON tasks (status, due_date);

-- Supports filtering tasks by priority
CREATE INDEX idx_tasks_priority ON tasks (priority);

-- Supports filtering/looking up all tasks belonging to a project (FK lookups, project task counts)
CREATE INDEX idx_tasks_project_id ON tasks (project_id);

INSERT INTO projects (name, description, created_at, updated_at) VALUES
    ('Website Revamp', 'Redesign and rebuild the marketing website', NOW(), NOW()),
    ('Mobile App', 'Native mobile application for customers', NOW(), NOW());
