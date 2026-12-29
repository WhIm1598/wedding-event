-- CR-33 (FN-ADM-CAL-02): what the assigned staff have to do at a session; NULL = no description.
ALTER TABLE bookings ADD COLUMN description VARCHAR(1000);
