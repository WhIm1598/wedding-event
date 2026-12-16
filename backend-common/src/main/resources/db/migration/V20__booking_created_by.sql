-- Who created a booking (CR-26, FN-ADM-CAL-02): staff see the bookings they created even when not assigned.
-- Existing bookings keep NULL.
ALTER TABLE bookings ADD COLUMN created_by UUID REFERENCES users (id);
