CREATE SCHEMA ep;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
SET search_path TO ep, pg_catalog;
CREATE TABLE unavailable (j integer PRIMARY KEY CHECK(j BETWEEN 0 AND 999));
CREATE TABLE effects (sid text PRIMARY KEY, j integer NOT NULL UNIQUE CHECK(j BETWEEN 0 AND 999),
 payload text NOT NULL, UNIQUE(j,sid));
CREATE TABLE invoices (sid text PRIMARY KEY, j integer NOT NULL UNIQUE, units integer NOT NULL CHECK(units=60),
 FOREIGN KEY(j,sid) REFERENCES effects(j,sid));
CREATE TABLE calls (seq bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, j integer NOT NULL CHECK(j BETWEEN 0 AND 999),
 sid text NOT NULL, payload text NOT NULL);
CREATE TABLE excess_charges (j integer NOT NULL, sid text NOT NULL, units integer NOT NULL CHECK(units=60),
 FOREIGN KEY(j,sid) REFERENCES effects(j,sid));
DO $policies$
DECLARE t text;
BEGIN
 FOREACH t IN ARRAY ARRAY['unavailable','effects','invoices','calls','excess_charges'] LOOP
   EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY',t);
   EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY',t);
   EXECUTE format('CREATE POLICY coordinator ON %I TO b_coordinator USING(true) WITH CHECK(true)',t);
   EXECUTE format('CREATE POLICY observer ON %I FOR SELECT TO b_reader USING(true)',t);
   EXECUTE format('CREATE POLICY tenant ON %I TO b_t0,b_t1 USING(current_user::text = ''b_t'' || (j/500)::text)
                   WITH CHECK(current_user::text = ''b_t'' || (j/500)::text)',t);
 END LOOP;
END;
$policies$;
GRANT USAGE ON SCHEMA ep TO b_coordinator,b_reader,b_t0,b_t1;
GRANT SELECT ON ALL TABLES IN SCHEMA ep TO b_coordinator,b_reader,b_t0,b_t1;
GRANT INSERT ON unavailable TO b_coordinator;
GRANT INSERT ON effects,invoices,calls,excess_charges TO b_coordinator,b_t0,b_t1;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA ep TO b_coordinator,b_t0,b_t1;
