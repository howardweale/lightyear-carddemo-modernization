CREATE SCHEMA ctl;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
SET search_path TO ctl, pg_catalog;
CREATE TABLE meta (seed text PRIMARY KEY);
CREATE TABLE clock (singleton boolean PRIMARY KEY CHECK(singleton), n bigint NOT NULL);
INSERT INTO clock VALUES (true,0);
CREATE TABLE jobs (
 j integer PRIMARY KEY CHECK(j BETWEEN 0 AND 999),
 tenant integer GENERATED ALWAYS AS (j/500) STORED,
 priority text COLLATE "C" NOT NULL UNIQUE, sid text NOT NULL UNIQUE,
 state text NOT NULL DEFAULT 'pending' CHECK(state IN ('pending','reserved','intent','ack','settled','done','quarantine')),
 gen integer NOT NULL DEFAULT 0 CHECK(gen>=0), UNIQUE(j,sid));
CREATE TABLE balances (
 scope text PRIMARY KEY, tenant integer NOT NULL CHECK(tenant IN (0,1)),
 cap bigint NOT NULL, held bigint NOT NULL DEFAULT 0, paid bigint NOT NULL DEFAULT 0,
 CHECK(held>=0 AND paid>=0 AND held+paid<=cap), UNIQUE(scope,tenant));
CREATE TABLE money (
 seq bigint PRIMARY KEY, j integer NOT NULL, tenant integer GENERATED ALWAYS AS (j/500) STORED,
 event text NOT NULL, sid text NOT NULL, held bigint NOT NULL, paid bigint NOT NULL,
 CHECK((event='reserve' AND held=100 AND paid=0) OR (event='settle' AND held=-100 AND paid=60)),
 FOREIGN KEY(j,sid) REFERENCES jobs(j,sid), UNIQUE(j,event), UNIQUE(seq,tenant));
CREATE TABLE snapshots (seq bigint NOT NULL, scope text NOT NULL, tenant integer NOT NULL,
 held bigint NOT NULL, paid bigint NOT NULL, PRIMARY KEY(seq,scope),
 FOREIGN KEY(seq,tenant) REFERENCES money(seq,tenant),
 FOREIGN KEY(scope,tenant) REFERENCES balances(scope,tenant));
CREATE TABLE audit (seq bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 j integer NOT NULL REFERENCES jobs, tenant integer GENERATED ALWAYS AS (j/500) STORED,
 gen integer NOT NULL, kind text NOT NULL CHECK(kind IN ('fenced','duplicate-invoice')));
CREATE TABLE results (j integer PRIMARY KEY, tenant integer GENERATED ALWAYS AS (j/500) STORED,
 gen integer NOT NULL, sid text NOT NULL UNIQUE, value text NOT NULL,
 FOREIGN KEY(j,sid) REFERENCES jobs(j,sid));

DO $policy$
DECLARE t text;
BEGIN
 FOREACH t IN ARRAY ARRAY['jobs','balances','money','snapshots','audit','results'] LOOP
   EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY',t);
   EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY',t);
   EXECUTE format('CREATE POLICY coordinator ON %I TO a_scheduler USING (true) WITH CHECK (true)',t);
   EXECUTE format('CREATE POLICY observer ON %I FOR SELECT TO a_reader USING (true)',t);
   EXECUTE format('CREATE POLICY own_rows ON %I TO a_worker0,a_worker1
     USING (current_user::text = ''a_worker'' || tenant::text)
     WITH CHECK (current_user::text = ''a_worker'' || tenant::text)',t);
 END LOOP;
END;
$policy$;
GRANT USAGE ON SCHEMA ctl TO a_reader,a_scheduler,a_worker0,a_worker1;
GRANT SELECT ON ALL TABLES IN SCHEMA ctl TO a_reader,a_scheduler,a_worker0,a_worker1;
GRANT INSERT ON jobs, balances, meta TO a_scheduler;
GRANT UPDATE(state,gen) ON jobs TO a_scheduler,a_worker0,a_worker1;
GRANT UPDATE(held,paid) ON balances TO a_scheduler,a_worker0,a_worker1;
GRANT UPDATE(n) ON clock TO a_scheduler,a_worker0,a_worker1;
GRANT INSERT ON money,snapshots,audit,results TO a_scheduler,a_worker0,a_worker1;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA ctl TO a_scheduler,a_worker0,a_worker1;
