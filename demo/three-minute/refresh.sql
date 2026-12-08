-- Run against a fresh copy of the presentation fixture with TZ=America/Toronto.
.bail on
PRAGMA foreign_keys=ON;
BEGIN;
CREATE TEMP TABLE rehearsal (now INTEGER, friday TEXT);
INSERT INTO rehearsal SELECT unixepoch(),date('now','localtime','+1 day','weekday 5');
WITH dates(id, start_time, duration) AS (
  SELECT 'friday-early',unixepoch(friday || ' 16:30','utc'),3600 FROM rehearsal
  UNION ALL SELECT 'friday-late',unixepoch(friday || ' 19:00','utc'),3600 FROM rehearsal
  UNION ALL SELECT 'saturday-catan',unixepoch(date(friday,'+1 day') || ' 19:00','utc'),5400 FROM rehearsal
  UNION ALL SELECT 'tennis',now-86400,3600 FROM rehearsal
  UNION ALL SELECT 'study',now+10800,2700 FROM rehearsal
)
UPDATE events SET (starts_at_ms,ends_at_ms) =
  (SELECT start_time*1000,(start_time+duration)*1000 FROM dates WHERE id=events.event_id);
UPDATE participations SET joined_at_ms=((SELECT now FROM rehearsal)-172800)*1000;
INSERT OR REPLACE INTO class_times SELECT 'u-gracie','CSC236H1F TUT0101 | FRIDAY | 16:00 | 17:00 | ' ||
   date(friday,'-28 days') || ' | ' || date(friday,'+28 days') FROM rehearsal;
UPDATE social_data SET value=strftime('%Y-%m-%dT%H:%M:%SZ',(SELECT now FROM rehearsal)-3600,'unixepoch')
  WHERE bucket='matches';
UPDATE social_data SET value=json_set(value,'$.at',strftime('%Y-%m-%dT%H:%M:%SZ',
  (SELECT now FROM rehearsal)-3660+60*CAST(item AS INTEGER),'unixepoch')) WHERE bucket='messages';
INSERT OR REPLACE INTO activity_views
    SELECT 'u-gracie','COMMUNITY_VIEW','gaming','gaming',date(now-86400,'unixepoch','localtime'),now-86400,0 FROM rehearsal;
COMMIT;
