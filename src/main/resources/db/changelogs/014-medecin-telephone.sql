--liquibase formatted sql

-- Fusion Fiche 2 : le telephone du medecin senior est imprime sur la fiche de visite de suivi.
-- Facultatif : les medecins existants n'en ont pas.

--changeset Mody:014-1-medecin-telephone
ALTER TABLE medecin ADD COLUMN telephone VARCHAR(30);
