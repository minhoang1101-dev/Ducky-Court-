SELECT table_name FROM information_schema.tables WHERE table_schema=current_schema() ORDER BY table_name;
SELECT count(*) AS invalid_wallets FROM wallets WHERE balance<0 OR reserved<0 OR reserved>balance;
SELECT count(*) AS paid_without_ticket FROM bookings b LEFT JOIN tickets t ON t.booking_id=b.id WHERE b.status='PAID' AND t.id IS NULL;
SELECT b.id FROM bookings b LEFT JOIN booking_slots s ON s.booking_id=b.id WHERE b.status='PAID' GROUP BY b.id HAVING count(s.start_hour)<>b.duration;

