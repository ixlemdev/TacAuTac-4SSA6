-- MS4 : base et utilisateur dédiés.
-- Docker : exécuté au premier démarrage. XAMPP : à exécuter une fois.
-- 'localhost' en plus de '%' : l'utilisateur anonyme de XAMPP passerait avant.
CREATE DATABASE IF NOT EXISTS tacautac_examen CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'examen_user'@'%' IDENTIFIED BY 'examen_pwd';
CREATE USER IF NOT EXISTS 'examen_user'@'localhost' IDENTIFIED BY 'examen_pwd';
GRANT ALL PRIVILEGES ON tacautac_examen.* TO 'examen_user'@'%';
GRANT ALL PRIVILEGES ON tacautac_examen.* TO 'examen_user'@'localhost';
FLUSH PRIVILEGES;
