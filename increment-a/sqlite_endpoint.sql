CREATE TABLE unavailable(j INTEGER PRIMARY KEY);
            CREATE TABLE excess_charges(j INTEGER, sid TEXT, units INTEGER);
            CREATE TABLE calls(seq INTEGER PRIMARY KEY, j INTEGER, sid TEXT, payload TEXT);
            CREATE TABLE effects(sid TEXT PRIMARY KEY, j INTEGER UNIQUE, payload TEXT);
            CREATE TABLE invoices(sid TEXT PRIMARY KEY, j INTEGER UNIQUE, units INTEGER);
