-- Registre de publication d'événements de Spring Modulith (outbox transactionnelle, voir ADR-004).
-- Un événement publié dans une transaction est d'abord écrit ici, dans la même transaction que les
-- données métier, puis marqué comme terminé une fois traité par son listener. Au redémarrage, les
-- publications non terminées peuvent être rejouées : aucun message n'est perdu.
-- Schéma aligné sur l'entité JPA de spring-modulith-events-jpa 2.2 (vérifié par ddl-auto=validate).

CREATE TABLE event_publication
(
    id                     UUID                     NOT NULL,
    listener_id            VARCHAR(512)             NOT NULL,
    event_type             VARCHAR(512)             NOT NULL,
    serialized_event       TEXT                     NOT NULL,
    publication_date       TIMESTAMP WITH TIME ZONE NOT NULL,
    completion_date        TIMESTAMP WITH TIME ZONE,
    last_resubmission_date TIMESTAMP WITH TIME ZONE,
    completion_attempts    INTEGER                  NOT NULL DEFAULT 0,
    status                 VARCHAR(32),
    CONSTRAINT pk_event_publication PRIMARY KEY (id)
);

-- Recherche des publications non terminées (rejeu au démarrage, supervision).
CREATE INDEX idx_event_publication_completion_date ON event_publication (completion_date);
