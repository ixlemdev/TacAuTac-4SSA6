-- MS1 : base et utilisateur dédiés.
-- Docker : exécuté au premier démarrage. XAMPP : à exécuter une fois.
-- 'localhost' en plus de '%' : l'utilisateur anonyme de XAMPP passerait avant.
CREATE DATABASE IF NOT EXISTS tacautac_profil CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'profil_user'@'%' IDENTIFIED BY 'profil_pwd';
CREATE USER IF NOT EXISTS 'profil_user'@'localhost' IDENTIFIED BY 'profil_pwd';
GRANT ALL PRIVILEGES ON tacautac_profil.* TO 'profil_user'@'%';
GRANT ALL PRIVILEGES ON tacautac_profil.* TO 'profil_user'@'localhost';
FLUSH PRIVILEGES;
