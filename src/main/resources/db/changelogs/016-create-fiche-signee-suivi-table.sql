--liquibase formatted sql

-- Fusion Fiche 2 : fiche de visite de suivi remplie et signee (PDF scanne), rattachee a une
-- visite_suivi. Table distincte de fiche_signee (Fiche 1), qui pointe vers consultation_initiale
-- et porte le circuit de visa de la Fiche 1. Une seule fiche par visite : la contrainte d'unicite
-- est le garde-fou contre deux imports simultanes (son index sert aussi aux recherches par visite).

--changeset Mody:016-1-create-fiche-signee-suivi
CREATE TABLE fiche_signee_suivi
(
    id            UUID                     NOT NULL,
    visite_id     UUID                     NOT NULL,
    nom_fichier   VARCHAR(255)             NOT NULL,
    type_contenu  VARCHAR(100)             NOT NULL,
    taille_octets BIGINT                   NOT NULL,
    date_import   TIMESTAMP WITH TIME ZONE NOT NULL,
    contenu       BYTEA                    NOT NULL,
    CONSTRAINT fiche_signee_suivi_pkey PRIMARY KEY (id),
    CONSTRAINT fk_fiche_signee_suivi_visite FOREIGN KEY (visite_id) REFERENCES visite_suivi (id),
    CONSTRAINT uk_fiche_signee_suivi_visite UNIQUE (visite_id)
);
