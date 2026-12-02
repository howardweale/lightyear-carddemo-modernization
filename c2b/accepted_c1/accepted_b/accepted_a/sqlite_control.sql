CREATE TABLE jobs(j INTEGER PRIMARY KEY, priority TEXT UNIQUE, sid TEXT UNIQUE,
              state TEXT NOT NULL DEFAULT 'pending', gen INTEGER DEFAULT 0);
            CREATE TABLE balances(scope TEXT PRIMARY KEY, cap INTEGER, held INTEGER DEFAULT 0,
              paid INTEGER DEFAULT 0, CHECK(held>=0 AND paid>=0 AND held+paid<=cap));
            CREATE TABLE money(seq INTEGER PRIMARY KEY, j INTEGER, event TEXT, sid TEXT,
              held INTEGER, paid INTEGER, UNIQUE(j,event));
            CREATE TABLE snapshots(seq INTEGER, scope TEXT, held INTEGER, paid INTEGER,
              PRIMARY KEY(seq,scope));
            CREATE TABLE audit(seq INTEGER PRIMARY KEY, j INTEGER, gen INTEGER, kind TEXT);
            CREATE TABLE results(j INTEGER PRIMARY KEY, gen INTEGER, sid TEXT UNIQUE, value TEXT);
            CREATE TABLE meta(seed TEXT NOT NULL);
