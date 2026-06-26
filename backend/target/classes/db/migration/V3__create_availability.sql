CREATE TABLE availability_rules (
  id UUID PRIMARY KEY,
  space_id UUID NOT NULL REFERENCES spaces(id),
  day_of_week INT NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  active BOOLEAN NOT NULL,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL
);

CREATE TABLE blocked_slots (
  id UUID PRIMARY KEY,
  space_id UUID NOT NULL REFERENCES spaces(id),
  start_at TIMESTAMP NOT NULL,
  end_at TIMESTAMP NOT NULL,
  reason VARCHAR(255),
  created_by UUID NOT NULL REFERENCES users(id),
  created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_availability_rules_space_day_active
  ON availability_rules (space_id, day_of_week, active);

CREATE INDEX idx_blocked_slots_space_time
  ON blocked_slots (space_id, start_at, end_at);
