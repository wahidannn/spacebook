CREATE TABLE spaces (
  id UUID PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  type VARCHAR(50) NOT NULL,
  description TEXT,
  capacity INT NOT NULL,
  price_per_hour NUMERIC(12,2) NOT NULL,
  image_url TEXT,
  status VARCHAR(50) NOT NULL,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_spaces_status ON spaces (status);
CREATE INDEX idx_spaces_type ON spaces (type);
