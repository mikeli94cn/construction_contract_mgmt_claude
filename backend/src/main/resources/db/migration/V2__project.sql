CREATE TABLE project (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(50) NOT NULL,
  name VARCHAR(200) NOT NULL,
  status VARCHAR(20) NOT NULL,
  owner_org_unit_id BIGINT NULL,
  start_date DATE NULL,
  end_date DATE NULL,
  budget DECIMAL(19,2) NOT NULL,
  version BIGINT NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_project_code UNIQUE (code),
  CONSTRAINT fk_project_org FOREIGN KEY (owner_org_unit_id) REFERENCES org_unit (id),
  CONSTRAINT ck_project_budget CHECK (budget >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE project_member (
  project_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  project_role VARCHAR(20) NOT NULL,
  PRIMARY KEY (project_id, user_id),
  CONSTRAINT fk_pm_project FOREIGN KEY (project_id) REFERENCES project (id),
  CONSTRAINT fk_pm_user FOREIGN KEY (user_id) REFERENCES app_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_pm_user ON project_member (user_id);
