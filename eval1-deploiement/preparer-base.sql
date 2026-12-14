-- À exécuter avec root APRÈS unishop_db.sql : compte applicatif dédié (moindre privilège).
CREATE USER IF NOT EXISTS 'unishop_user'@'localhost' IDENTIFIED BY 'unishop_pwd';
GRANT SELECT, INSERT, UPDATE ON unishop_db.* TO 'unishop_user'@'localhost';
FLUSH PRIVILEGES;
