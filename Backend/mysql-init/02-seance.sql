-- MS3 : base et utilisateur dédiés.
-- Docker : exécuté au premier démarrage. XAMPP : à exécuter une fois.
-- 'localhost' en plus de '%' : l'utilisateur anonyme de XAMPP passerait avant.
CREATE DATABASE IF NOT EXISTS tacautac_seance CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'seance_user'@'%' IDENTIFIED BY 'seance_pwd';
CREATE USER IF NOT EXISTS 'seance_user'@'localhost' IDENTIFIED BY 'seance_pwd';
GRANT ALL PRIVILEGES ON tacautac_seance.* TO 'seance_user'@'%';
GRANT ALL PRIVILEGES ON tacautac_seance.* TO 'seance_user'@'localhost';
FLUSH PRIVILEGES;
