# Reproduce on exact source a7c4220

Create a separate checkout at a7c4220; build Maven/dependencies first. Run `py <this-evidence-directory>/prepare-deadlock.py` with cwd at that checkout, then `./target/deadlock-review/verify-deadlock.ps1 -PostgresBin <pg16/bin> -Check E2eeDevice`. The modified fixture is based on the author fixture, with one lock-prefix/production PREPARE barrier case inserted before deviceB revoke. Production files are not modified. This is service/DAO MINE-prefix reproduction, not two full TLS calls in the added case.

Actual: baseline57 PASS separately; added case PREPARE SQLSTATE40P01; no-deadlock assertion FAIL. PG excerpt identifies group_epoch_members INSERT vs chat_groups FOR UPDATE, FK KEY SHARE on users. Caller expects failure on unfixed source; DB is temporary and stopped afterward.
