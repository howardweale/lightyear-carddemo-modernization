-- Db2 for z/OS work unit. One partition per account and instruction
-- in this exercise. The two rows share one commit boundary.
CREATE TABLE ACCOUNT_BOOK (
  ACCOUNT_NO DECIMAL(6,0) NOT NULL PRIMARY KEY,
  SPENDABLE DECIMAL(9,0) NOT NULL,
  SUSPENSE DECIMAL(9,0) NOT NULL,
  INCOME DECIMAL(9,0) NOT NULL,
  REVISION DECIMAL(4,0) NOT NULL
);
CREATE TABLE OUTBOX (
  REQUEST_ID DECIMAL(6,0) NOT NULL PRIMARY KEY,
  ACCOUNT_NO DECIMAL(6,0) NOT NULL REFERENCES ACCOUNT_BOOK,
  AFTER_IMAGE CHAR(41) NOT NULL
);
-- Static host statement list. Dispatch with a fresh snapshot after
-- any conflict. Never use a timed-out response as authority to debit.
SELECT SPENDABLE, SUSPENSE, INCOME, REVISION
  INTO :BR-BALANCE, :BR-SUSPENSE, :BR-INCOME, :BR-SEQ
  FROM ACCOUNT_BOOK WHERE ACCOUNT_NO = :ACCT FOR UPDATE WITH RS;
SELECT AFTER_IMAGE INTO :ITEM-PART
  FROM OUTBOX WHERE REQUEST_ID = :BR-KEY AND ACCOUNT_NO = :ACCT
  FOR UPDATE WITH RS;
-- Writer D only. Both statements must affect exactly one row.
UPDATE ACCOUNT_BOOK SET SPENDABLE = :BR-BALANCE, SUSPENSE = :BR-SUSPENSE,
  INCOME = :BR-INCOME, REVISION = :BR-SEQ
  WHERE ACCOUNT_NO = :ACCT AND REVISION = :OLD-SEQ;
UPDATE OUTBOX SET AFTER_IMAGE = :ITEM-PART
  WHERE REQUEST_ID = :BR-KEY AND ACCOUNT_NO = :ACCT;
-- On SQLCODE -911 discard both after-images. Zero rows means rollback.
-- On complete success only, commit. Writer X creates no work.
COMMIT;
