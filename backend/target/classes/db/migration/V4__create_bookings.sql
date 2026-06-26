CREATE TABLE bookings (
    id UUID PRIMARY KEY,
    booking_code VARCHAR(50) NOT NULL UNIQUE,
    customer_id UUID NOT NULL REFERENCES users(id),
    space_id UUID NOT NULL REFERENCES spaces(id),
    start_at TIMESTAMP NOT NULL,
    end_at TIMESTAMP NOT NULL,
    status VARCHAR(50) NOT NULL,
    total_price NUMERIC(12, 2) NOT NULL,
    notes TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    cancelled_at TIMESTAMP
);

CREATE INDEX idx_bookings_customer_created_at ON bookings(customer_id, created_at);
CREATE INDEX idx_bookings_space_time ON bookings(space_id, start_at, end_at);
CREATE INDEX idx_bookings_status ON bookings(status);
