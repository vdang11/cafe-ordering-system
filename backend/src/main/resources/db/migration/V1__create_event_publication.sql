CREATE TABLE event_publication (
                                   id                     BINARY(16)   NOT NULL,
                                   listener_id            VARCHAR(512) NOT NULL,
                                   event_type             VARCHAR(512) NOT NULL,
                                   serialized_event       TEXT         NOT NULL,
                                   publication_date       DATETIME(6)  NOT NULL,
                                   completion_date        DATETIME(6),
                                   status                 VARCHAR(20),
                                   completion_attempts    INT          NOT NULL DEFAULT 0,
                                   last_resubmission_date DATETIME(6),
                                   PRIMARY KEY (id)
);