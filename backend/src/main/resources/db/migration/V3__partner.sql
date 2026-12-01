CREATE TABLE business_partner (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(50) NOT NULL,
  name VARCHAR(200) NOT NULL,
  type VARCHAR(20) NOT NULL,
  status VARCHAR(20) NOT NULL,
  tax_no VARCHAR(50) NULL,
  contact_name VARCHAR(200) NULL,
  phone VARCHAR(50) NULL,
  email VARCHAR(200) NULL,
  address VARCHAR(500) NULL,
  version BIGINT NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_partner_code UNIQUE (code),
  CONSTRAINT uq_partner_tax_no UNIQUE (tax_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE partner_bank_account (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  partner_id BIGINT NOT NULL,
  bank_name VARCHAR(200) NOT NULL,
  account_no VARCHAR(100) NOT NULL,
  account_name VARCHAR(200) NOT NULL,
  version BIGINT NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_partner_account UNIQUE (partner_id, account_no),
  CONSTRAINT fk_pba_partner FOREIGN KEY (partner_id) REFERENCES business_partner (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
