CREATE TABLE IF NOT EXISTS employees (
    id varchar(36) PRIMARY KEY,
    name varchar(120) NOT NULL,
    email varchar(254) NOT NULL UNIQUE,
    password_hash varchar(255) NOT NULL,
    phone varchar(30),
    title varchar(100),
    enabled boolean NOT NULL DEFAULT true,
    expires_at timestamp with time zone NOT NULL,
    created_at timestamp with time zone NOT NULL,
    updated_at timestamp with time zone NOT NULL
);

CREATE TABLE IF NOT EXISTS employee_allowed_tabs (
    employee_id varchar(36) NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    tab_id varchar(40) NOT NULL,
    PRIMARY KEY (employee_id, tab_id)
);
