CREATE DATABASE IF NOT EXISTS ticket_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE ticket_db;

-- ──────────── 회원 ────────────
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    email       VARCHAR(100) NOT NULL UNIQUE,
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER',
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_users_username (username),
    INDEX idx_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ──────────── 공연 ────────────
CREATE TABLE IF NOT EXISTS events (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(200) NOT NULL,
    venue        VARCHAR(200) NOT NULL,
    description  TEXT,
    start_date   DATETIME     NOT NULL,
    open_at      DATETIME     NOT NULL,
    total_seats  INT          NOT NULL,
    status       VARCHAR(20)  NOT NULL DEFAULT 'SCHEDULED',
    created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_events_status_open_at (status, open_at),
    INDEX idx_events_start_date (start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ──────────── 좌석 ────────────
CREATE TABLE IF NOT EXISTS seats (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    event_id     BIGINT      NOT NULL,
    seat_number  VARCHAR(20) NOT NULL,
    grade        VARCHAR(10) NOT NULL,
    price        INT         NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_seats_event_number (event_id, seat_number),
    INDEX idx_seats_event_status (event_id, status),
    CONSTRAINT fk_seats_event FOREIGN KEY (event_id) REFERENCES events(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ──────────── 임시 예약 ────────────
CREATE TABLE IF NOT EXISTS reservations (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    user_id        BIGINT      NOT NULL,
    event_id       BIGINT      NOT NULL,
    seat_id        BIGINT      NOT NULL,
    amount         INT         NOT NULL DEFAULT 0,
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    expires_at     DATETIME    NOT NULL,
    reserved_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    confirmed_at   DATETIME,
    canceled_at    DATETIME,
    created_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_reservations_user (user_id),
    INDEX idx_reservations_event (event_id),
    INDEX idx_reservations_seat_status (seat_id, status),
    INDEX idx_reservations_expires (expires_at, status),
    CONSTRAINT fk_reservations_user  FOREIGN KEY (user_id)  REFERENCES users(id),
    CONSTRAINT fk_reservations_event FOREIGN KEY (event_id) REFERENCES events(id),
    CONSTRAINT fk_reservations_seat  FOREIGN KEY (seat_id)  REFERENCES seats(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ──────────── 결제 ────────────
CREATE TABLE IF NOT EXISTS payments (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    reservation_id     BIGINT       NOT NULL,
    user_id            BIGINT       NOT NULL,
    amount             INT          NOT NULL,
    status             VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    pg_transaction_id  VARCHAR(100),
    failure_reason     VARCHAR(255),
    paid_at            DATETIME,
    failed_at          DATETIME,
    created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_payments_reservation (reservation_id),
    INDEX idx_payments_user (user_id),
    INDEX idx_payments_status (status),
    CONSTRAINT fk_payments_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ──────────── 대기열 진입 로그 ────────────
CREATE TABLE IF NOT EXISTS queue_logs (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    user_id     BIGINT      NOT NULL,
    event_id    BIGINT      NOT NULL,
    entered_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    admitted_at DATETIME,
    PRIMARY KEY (id),
    INDEX idx_queue_logs_event_user (event_id, user_id),
    INDEX idx_queue_logs_entered (event_id, entered_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
