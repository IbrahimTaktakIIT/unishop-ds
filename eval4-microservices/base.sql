-- Une base et un compte par service : aucun service ne peut lire les données de l'autre.
DROP DATABASE IF EXISTS unishop_catalogue;
DROP DATABASE IF EXISTS unishop_commandes;
CREATE DATABASE unishop_catalogue CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE unishop_commandes CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE unishop_catalogue;
CREATE TABLE Produit (
  id INT PRIMARY KEY AUTO_INCREMENT,
  nom VARCHAR(120) NOT NULL,
  description TEXT,
  prix DECIMAL(10,2) NOT NULL,
  categorie VARCHAR(80) NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  CONSTRAINT chk_produit_stock CHECK (stock >= 0)
) ENGINE=InnoDB;
CREATE TABLE Reservation (
  reference CHAR(36) PRIMARY KEY,
  statut VARCHAR(20) NOT NULL,
  creee_le DATETIME NOT NULL
) ENGINE=InnoDB;
CREATE TABLE LigneReservation (
  reservation_ref CHAR(36) NOT NULL,
  produit_id INT NOT NULL,
  produit_nom VARCHAR(120) NOT NULL,
  prix_unitaire DECIMAL(10,2) NOT NULL,
  quantite INT NOT NULL,
  PRIMARY KEY (reservation_ref, produit_id),
  CONSTRAINT fk_ligne_reservation FOREIGN KEY (reservation_ref) REFERENCES Reservation(reference)
) ENGINE=InnoDB;
INSERT INTO Produit (nom, description, prix, categorie, stock) VALUES
 ('Ordinateur portable', 'Ordinateur portable pour les études et le développement.', 1899.00, 'Informatique', 12),
 ('Souris sans fil', 'Souris sans fil avec récepteur USB.', 49.90, 'Accessoires', 40),
 ('Clavier USB', 'Clavier USB AZERTY.', 69.00, 'Accessoires', 25),
 ('Casque audio', 'Casque audio filaire avec microphone.', 119.50, 'Audio', 18);

USE unishop_commandes;
CREATE TABLE Client (
  id INT PRIMARY KEY AUTO_INCREMENT,
  nom VARCHAR(120) NOT NULL,
  email VARCHAR(180) NOT NULL
) ENGINE=InnoDB;
CREATE TABLE Commande (
  id INT PRIMARY KEY AUTO_INCREMENT,
  client_id INT NOT NULL,
  date_commande DATETIME NOT NULL,
  statut VARCHAR(30) NOT NULL,
  montant_total DECIMAL(10,2) NOT NULL,
  reference_reservation CHAR(36) NOT NULL,
  CONSTRAINT fk_commande_client FOREIGN KEY (client_id) REFERENCES Client(id)
) ENGINE=InnoDB;
-- Pas de clé étrangère vers Produit : le produit appartient à l'autre service (nom et prix sont copiés)
CREATE TABLE LigneCommande (
  commande_id INT NOT NULL,
  produit_id INT NOT NULL,
  produit_nom VARCHAR(120) NOT NULL,
  quantite INT NOT NULL,
  prix_unitaire DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (commande_id, produit_id),
  CONSTRAINT fk_ligne_commande FOREIGN KEY (commande_id) REFERENCES Commande(id)
) ENGINE=InnoDB;
-- Journal des réservations dont la commande n'est pas encore enregistrée (compensation)
CREATE TABLE ReservationEnCours (
  reference CHAR(36) PRIMARY KEY,
  creee_le DATETIME NOT NULL
) ENGINE=InnoDB;

CREATE USER IF NOT EXISTS 'catalogue_app'@'localhost' IDENTIFIED BY 'catalogue_pwd';
CREATE USER IF NOT EXISTS 'commande_app'@'localhost' IDENTIFIED BY 'commande_pwd';
GRANT SELECT, INSERT, UPDATE, DELETE ON unishop_catalogue.* TO 'catalogue_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON unishop_commandes.* TO 'commande_app'@'localhost';
