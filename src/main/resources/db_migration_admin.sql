-- Create admins table to track ADMIN accounts mapped to users table
-- Assumes existing `users` table with columns: id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(100) UNIQUE, password_hash TEXT/VARCHAR, role VARCHAR(20)

CREATE TABLE IF NOT EXISTS admins (
  user_id BIGINT PRIMARY KEY,
  username VARCHAR(100) NOT NULL UNIQUE,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_admin_user FOREIGN KEY (user_id) REFERENCES users(id)
);

