-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 25, 2026 at 09:10 PM
-- Server version: 10.4.32-MariaDB
-- PHP Version: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `trajetdb`
--

-- --------------------------------------------------------

--
-- Table structure for table `alerte_trajet`
--

CREATE TABLE `alerte_trajet` (
                                 `id` bigint(20) NOT NULL,
                                 `active` bit(1) NOT NULL,
                                 `date_souhaitee` date DEFAULT NULL,
                                 `utilisateur_id` bigint(20) DEFAULT NULL,
                                 `ville_arrivee` varchar(255) DEFAULT NULL,
                                 `ville_depart` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Table structure for table `etape_trajet`
--

CREATE TABLE `etape_trajet` (
                                `id` bigint(20) NOT NULL,
                                `heure_passage` time DEFAULT NULL,
                                `latitude` double NOT NULL,
                                `longitude` double NOT NULL,
                                `ordre` int(11) NOT NULL,
                                `ville` varchar(255) DEFAULT NULL,
                                `trajet_id` bigint(20) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `etape_trajet`
--

INSERT INTO `etape_trajet` (`id`, `heure_passage`, `latitude`, `longitude`, `ordre`, `ville`, `trajet_id`) VALUES
                                                                                                               (1, '09:30:00', 35.82, 10.63, 1, 'Sousse', 1),
                                                                                                               (2, '10:00:00', 35.77, 10.82, 2, 'Monastir', 1),
                                                                                                               (3, '09:30:00', 35.82, 10.63, 1, 'Sousse', 2),
                                                                                                               (4, '10:00:00', 35.77, 10.82, 2, 'Monastir', 2);

-- --------------------------------------------------------

--
-- Table structure for table `evenement_traite`
--

CREATE TABLE `evenement_traite` (
                                    `id` varchar(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `evenement_traite`
--

INSERT INTO `evenement_traite` (`id`) VALUES
                                          ('ANNULEE:700'),
                                          ('CONFIRMEE:700');

-- --------------------------------------------------------

--
-- Table structure for table `trajet`
--

CREATE TABLE `trajet` (
                          `id` bigint(20) NOT NULL,
                          `conducteur_id` bigint(20) DEFAULT NULL,
                          `date_depart` datetime(6) DEFAULT NULL,
                          `lat_arrivee` double NOT NULL,
                          `lat_depart` double NOT NULL,
                          `lng_arrivee` double NOT NULL,
                          `lng_depart` double NOT NULL,
                          `places_restantes` int(11) NOT NULL,
                          `places_total` int(11) NOT NULL,
                          `prix_par_place` decimal(38,2) DEFAULT NULL,
                          `statut` enum('ANNULE','EN_COURS','PLANIFIE','TERMINE') DEFAULT NULL,
                          `vehicule_id` bigint(20) DEFAULT NULL,
                          `ville_arrivee` varchar(255) DEFAULT NULL,
                          `ville_depart` varchar(255) DEFAULT NULL,
                          `trajet_recurrent_id` bigint(20) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `trajet`
--

INSERT INTO `trajet` (`id`, `conducteur_id`, `date_depart`, `lat_arrivee`, `lat_depart`, `lng_arrivee`, `lng_depart`, `places_restantes`, `places_total`, `prix_par_place`, `statut`, `vehicule_id`, `ville_arrivee`, `ville_depart`, `trajet_recurrent_id`) VALUES
                                                                                                                                                                                                                                                                 (1, 1, '2026-12-01 08:30:00.000000', 34.74, 36.8, 10.76, 10.18, 1, 4, 15.50, 'PLANIFIE', 10, 'Sfax', 'Tunis', NULL),
                                                                                                                                                                                                                                                                 (2, 1, '2026-12-01 08:00:00.000000', 34.74, 36.8, 10.76, 10.18, 4, 4, 15.50, 'TERMINE', 10, 'Sfax', 'Tunis', NULL),
                                                                                                                                                                                                                                                                 (3, 2, '2026-12-25 09:30:00.000000', 36.8065, 35.6781, 10.1815, 10.0963, 1, 3, 15.00, 'TERMINE', 1, 'Tunis', 'Kairouan', NULL),
                                                                                                                                                                                                                                                                 (4, 2, '2027-03-01 08:00:00.000000', 34.74, 36.8, 10.76, 10.18, 4, 4, 15.50, 'TERMINE', 10, 'Sfax', 'Tunis', NULL),
                                                                                                                                                                                                                                                                 (5, 3, '2027-03-01 08:30:00.000000', 34.74, 36.8, 10.76, 10.18, 3, 4, 15.50, 'TERMINE', 10, 'Sfax', 'Tunis', NULL),
                                                                                                                                                                                                                                                                 (6, 2, '2027-03-01 08:00:00.000000', 34.74, 36.8, 10.76, 10.18, 4, 4, 15.50, 'ANNULE', 10, 'Sfax', 'Tunis', NULL),
                                                                                                                                                                                                                                                                 (7, 1, '2027-01-10 08:30:00.000000', 34.74, 36.8, 10.76, 10.18, 3, 4, 15.00, 'PLANIFIE', 10, 'Sfax', 'Tunis', NULL);

-- --------------------------------------------------------

--
-- Table structure for table `trajet_recurrent`
--

CREATE TABLE `trajet_recurrent` (
                                    `id` bigint(20) NOT NULL,
                                    `conducteur_id` bigint(20) DEFAULT NULL,
                                    `date_fin` date DEFAULT NULL,
                                    `heure` time DEFAULT NULL,
                                    `ville_arrivee` varchar(255) DEFAULT NULL,
                                    `ville_depart` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `trajet_recurrent`
--

INSERT INTO `trajet_recurrent` (`id`, `conducteur_id`, `date_fin`, `heure`, `ville_arrivee`, `ville_depart`) VALUES
    (1, 1, '2026-12-31', '07:30:00', 'Sousse', 'Tunis');

-- --------------------------------------------------------

--
-- Table structure for table `trajet_recurrent_jours`
--

CREATE TABLE `trajet_recurrent_jours` (
                                          `trajet_recurrent_id` bigint(20) NOT NULL,
                                          `jours` enum('FRIDAY','MONDAY','SATURDAY','SUNDAY','THURSDAY','TUESDAY','WEDNESDAY') DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `trajet_recurrent_jours`
--

INSERT INTO `trajet_recurrent_jours` (`trajet_recurrent_id`, `jours`) VALUES
                                                                          (1, 'MONDAY'),
                                                                          (1, 'WEDNESDAY'),
                                                                          (1, 'FRIDAY');

--
-- Indexes for dumped tables
--

--
-- Indexes for table `alerte_trajet`
--
ALTER TABLE `alerte_trajet`
    ADD PRIMARY KEY (`id`);

--
-- Indexes for table `etape_trajet`
--
ALTER TABLE `etape_trajet`
    ADD PRIMARY KEY (`id`),
  ADD KEY `FK6annojgwnfoddkaie2jysmx1h` (`trajet_id`);

--
-- Indexes for table `evenement_traite`
--
ALTER TABLE `evenement_traite`
    ADD PRIMARY KEY (`id`);

--
-- Indexes for table `trajet`
--
ALTER TABLE `trajet`
    ADD PRIMARY KEY (`id`),
  ADD KEY `FKa8db0o1ge1mpgb80vueva24to` (`trajet_recurrent_id`);

--
-- Indexes for table `trajet_recurrent`
--
ALTER TABLE `trajet_recurrent`
    ADD PRIMARY KEY (`id`);

--
-- Indexes for table `trajet_recurrent_jours`
--
ALTER TABLE `trajet_recurrent_jours`
    ADD KEY `FKk5e6dswmfvoun8pokq4nknjfi` (`trajet_recurrent_id`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `alerte_trajet`
--
ALTER TABLE `alerte_trajet`
    MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `etape_trajet`
--
ALTER TABLE `etape_trajet`
    MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT for table `trajet`
--
ALTER TABLE `trajet`
    MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=8;

--
-- AUTO_INCREMENT for table `trajet_recurrent`
--
ALTER TABLE `trajet_recurrent`
    MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `etape_trajet`
--
ALTER TABLE `etape_trajet`
    ADD CONSTRAINT `FK6annojgwnfoddkaie2jysmx1h` FOREIGN KEY (`trajet_id`) REFERENCES `trajet` (`id`);

--
-- Constraints for table `trajet`
--
ALTER TABLE `trajet`
    ADD CONSTRAINT `FKa8db0o1ge1mpgb80vueva24to` FOREIGN KEY (`trajet_recurrent_id`) REFERENCES `trajet_recurrent` (`id`);

--
-- Constraints for table `trajet_recurrent_jours`
--
ALTER TABLE `trajet_recurrent_jours`
    ADD CONSTRAINT `FKk5e6dswmfvoun8pokq4nknjfi` FOREIGN KEY (`trajet_recurrent_id`) REFERENCES `trajet_recurrent` (`id`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
