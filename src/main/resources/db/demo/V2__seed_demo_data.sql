-- LogSentinel demonstration data.
--
-- Loaded only when LOGSENTINEL_DEMO_DATA=true (see JpaPersistence), tracked in its own
-- flyway_demo_history table, and never applied to a real deployment.
--
-- Demo accounts (passwords are public, for demonstrations only):
--   demo.admin       / Admin#Demo2026    ADMIN
--   sara.analyst     / Analyst#Demo2026  ANALYST
--   youssef.analyst  / Analyst#Demo2026  ANALYST
--   karim.analyst    / Analyst#Demo2026  ANALYST
--   nadia.analyst    / Analyst#Demo2026  ANALYST (disabled account)
--
-- Every date is relative to now(), so the dashboard always shows recent activity. The data
-- follows the application's rules: resolved incidents have an investigation note, only
-- CRITICAL incidents go through UNDER_REVIEW, and the history replays each status change.

-- Builds one incident with its log lines (in the raw formats the parsers read), the detection
-- event and its evidence, the status history and an optional investigation note.
CREATE FUNCTION pg_temp.demo_incident(
    p_title text,
    p_rule bigint,          -- null for an incident reported manually
    p_severity text,        -- null: the rule's severity
    p_status text,
    p_analyst bigint,
    p_admin bigint,
    p_ip text,
    p_started timestamptz,
    p_kind text,            -- 'ssh' or 'apache'
    p_count int,            -- number of log lines
    p_target text,          -- SSH user name, or requested path
    p_http_status int,
    p_resolve_after interval,
    p_note text,
    p_description text)     -- null: generated from the rule name
RETURNS bigint
LANGUAGE plpgsql AS $f$
DECLARE
    v_rule_name text;
    v_severity text;
    v_analyst text;
    v_admin text;
    v_created timestamptz := p_started + make_interval(secs => 20 * greatest(p_count, 1));
    v_resolved timestamptz;
    v_incident bigint;
    v_event bigint;
    v_log bigint;
    v_logs bigint[] := '{}';
    v_ts timestamptz;
    v_previous text;
    i int;
BEGIN
    SELECT username INTO v_analyst FROM app_user WHERE id = p_analyst;
    SELECT username INTO v_admin FROM app_user WHERE id = p_admin;
    IF p_rule IS NOT NULL THEN
        SELECT name, severity INTO v_rule_name, v_severity FROM detection_rule WHERE id = p_rule;
    END IF;
    v_severity := coalesce(p_severity, v_severity);
    IF p_status = 'RESOLVED' THEN
        v_resolved := v_created + p_resolve_after;
    END IF;

    INSERT INTO incident (title, description, severity, status, assigned_analyst_id, source_ip,
                          rule_id, created_at, resolved_at)
    VALUES (p_title,
            coalesce(p_description, 'Detection rule triggered: ' || v_rule_name),
            v_severity, p_status, p_analyst, p_ip, p_rule, v_created, v_resolved)
    RETURNING id INTO v_incident;

    FOR i IN 1..p_count LOOP
        v_ts := p_started + make_interval(secs => 20 * (i - 1));
        IF p_kind = 'ssh' THEN
            INSERT INTO security_log (log_type, severity, source_ip, raw_line, source, username,
                                      description, occurred_at, imported_at)
            VALUES ('LOGIN_FAILED', 'MEDIUM', p_ip,
                    format('%s bastion sshd[%s]: Failed password for %s from %s port %s ssh2',
                           to_char(v_ts AT TIME ZONE 'UTC', 'Mon DD HH24:MI:SS'),
                           2000 + i, p_target, p_ip, 40000 + i * 7),
                    'SSH', p_target, 'Failed SSH authentication', v_ts, v_created)
            RETURNING id INTO v_log;
        ELSE
            INSERT INTO security_log (log_type, severity, source_ip, raw_line, source, username,
                                      description, occurred_at, imported_at)
            VALUES (CASE WHEN p_http_status = 403 THEN 'PERMISSION_DENIED' ELSE 'HTTP_REQUEST' END,
                    CASE WHEN p_http_status >= 500 THEN 'HIGH'
                         WHEN p_http_status = 403 THEN 'MEDIUM' ELSE 'LOW' END,
                    p_ip,
                    format('%s - - [%s] "GET %s HTTP/1.1" %s %s "-" "Mozilla/5.0 (compatible; scanner)"',
                           p_ip, to_char(v_ts AT TIME ZONE 'UTC', 'DD/Mon/YYYY:HH24:MI:SS +0000'),
                           p_target, p_http_status, 150 + i),
                    'APACHE', NULL,
                    format('HTTP %s request to %s', p_http_status, p_target),
                    v_ts, v_created)
            RETURNING id INTO v_log;
        END IF;
        v_logs := v_logs || v_log;
    END LOOP;

    IF p_rule IS NOT NULL THEN
        INSERT INTO security_event (rule_id, incident_id, source_ip, severity, detected_at, description)
        VALUES (p_rule, v_incident, p_ip, v_severity, v_created,
                'Detection rule triggered: ' || v_rule_name)
        RETURNING id INTO v_event;
        INSERT INTO security_event_evidence (event_id, log_id)
        SELECT v_event, unnest(v_logs);
        INSERT INTO incident_history (incident_id, previous_status, new_status, changed_by, comment, changed_at)
        VALUES (v_incident, NULL, 'OPEN', '', 'Incident created automatically', v_created);
    ELSE
        INSERT INTO incident_history (incident_id, previous_status, new_status, changed_by, comment, changed_at)
        VALUES (v_incident, NULL, 'OPEN', v_admin, 'Incident reported manually', v_created);
    END IF;

    v_previous := 'OPEN';
    IF p_status IN ('IN_PROGRESS', 'UNDER_REVIEW', 'RESOLVED') THEN
        INSERT INTO incident_history (incident_id, previous_status, new_status, changed_by, comment, changed_at)
        VALUES (v_incident, 'OPEN', 'IN_PROGRESS', v_analyst, '', v_created + interval '30 minutes');
        v_previous := 'IN_PROGRESS';
    END IF;
    IF p_note IS NOT NULL THEN
        INSERT INTO investigation_note (incident_id, author_id, content, created_at, updated_at)
        VALUES (v_incident, p_analyst, p_note,
                v_created + interval '45 minutes', v_created + interval '45 minutes');
    END IF;
    IF v_severity = 'CRITICAL' AND p_status IN ('UNDER_REVIEW', 'RESOLVED') THEN
        INSERT INTO incident_history (incident_id, previous_status, new_status, changed_by, comment, changed_at)
        VALUES (v_incident, 'IN_PROGRESS', 'UNDER_REVIEW', v_admin, '', v_created + interval '2 hours');
        v_previous := 'UNDER_REVIEW';
    END IF;
    IF p_status = 'RESOLVED' THEN
        INSERT INTO incident_history (incident_id, previous_status, new_status, changed_by, comment, changed_at)
        VALUES (v_incident, v_previous, 'RESOLVED', v_analyst, '', v_resolved);
    END IF;
    RETURN v_incident;
END;
$f$;

DO $seed$
DECLARE
    admin_hash constant text := '$2a$10$n0KWEzjomse/Pcg2Oh4b/.Cq3AWbyCqLnI3YuBnkoIm.gag5YlAWS';
    analyst_hash constant text := '$2a$10$W6b/Lap/PCWnQb/MaJnQ4./pcuAp2/WrZkmnjKUTucCIxWsq4ky36';
    v_admin bigint;
    v_sara bigint;
    v_youssef bigint;
    v_karim bigint;
    r_ssh bigint;
    r_block bigint;
    r_wp bigint;
    r_env bigint;
    r_passwd bigint;
BEGIN
    -- Accounts (kept if an account with the same name or email already exists).
    INSERT INTO app_user (username, email, password_hash, role_id, active, created_at)
    SELECT u.username, u.email, u.hash, r.id, u.active, now() - interval '40 days'
    FROM (VALUES
            ('demo.admin', 'demo.admin@logsentinel.local', admin_hash, 'ADMIN', true),
            ('sara.analyst', 'sara.analyst@logsentinel.local', analyst_hash, 'ANALYST', true),
            ('youssef.analyst', 'youssef.analyst@logsentinel.local', analyst_hash, 'ANALYST', true),
            ('karim.analyst', 'karim.analyst@logsentinel.local', analyst_hash, 'ANALYST', true),
            ('nadia.analyst', 'nadia.analyst@logsentinel.local', analyst_hash, 'ANALYST', false))
         AS u(username, email, hash, role, active)
    JOIN role r ON r.name = u.role
    ON CONFLICT DO NOTHING;

    SELECT id INTO v_admin FROM app_user WHERE username = 'demo.admin';
    SELECT id INTO v_sara FROM app_user WHERE username = 'sara.analyst';
    SELECT id INTO v_youssef FROM app_user WHERE username = 'youssef.analyst';
    SELECT id INTO v_karim FROM app_user WHERE username = 'karim.analyst';

    -- Detection rules. The sample files in samples/ trigger each enabled rule.
    INSERT INTO detection_rule (name, rule_type, severity, threshold, time_window_minutes, pattern, enabled, created_at)
    VALUES ('SSH brute force', 'THRESHOLD_COUNT', 'HIGH', 5, 10, NULL, true, now() - interval '35 days')
    RETURNING id INTO r_ssh;
    INSERT INTO detection_rule (name, rule_type, severity, threshold, time_window_minutes, pattern, enabled, created_at)
    VALUES ('Known malicious IP 203.0.113.66', 'BLOCKED_IP', 'CRITICAL', 1, 1, '203.0.113.66', true, now() - interval '35 days')
    RETURNING id INTO r_block;
    INSERT INTO detection_rule (name, rule_type, severity, threshold, time_window_minutes, pattern, enabled, created_at)
    VALUES ('WordPress login probing', 'SENSITIVE_URL', 'MEDIUM', 1, 10, '/wp-login.php', true, now() - interval '35 days')
    RETURNING id INTO r_wp;
    INSERT INTO detection_rule (name, rule_type, severity, threshold, time_window_minutes, pattern, enabled, created_at)
    VALUES ('Secrets file probing (.env)', 'SENSITIVE_URL', 'HIGH', 1, 10, '/.env', true, now() - interval '35 days')
    RETURNING id INTO r_env;
    INSERT INTO detection_rule (name, rule_type, severity, threshold, time_window_minutes, pattern, enabled, created_at)
    VALUES ('Path traversal to /etc/passwd', 'SENSITIVE_URL', 'CRITICAL', 1, 10, '/etc/passwd', true, now() - interval '35 days')
    RETURNING id INTO r_passwd;
    INSERT INTO detection_rule (name, rule_type, severity, threshold, time_window_minutes, pattern, enabled, created_at)
    VALUES ('Credential stuffing (strict)', 'THRESHOLD_COUNT', 'CRITICAL', 20, 5, NULL, false, now() - interval '35 days');

    -- Incidents, oldest first.
    PERFORM pg_temp.demo_incident('Security incident: SSH brute force', r_ssh, NULL, 'RESOLVED', v_sara, v_admin,
        '198.51.100.23', now() - interval '26 days 4 hours', 'ssh', 8, 'root', NULL, interval '5 hours',
        'IP blocked on the bastion firewall. Root login over SSH is now disabled.', NULL);
    PERFORM pg_temp.demo_incident('Security incident: Secrets file probing (.env)', r_env, NULL, 'RESOLVED', v_sara, v_admin,
        '203.0.113.40', now() - interval '21 days 2 hours', 'apache', 5, '/.env', 403, interval '2 days',
        'The .env file is not served (403). Rotated the API keys as a precaution.', NULL);
    PERFORM pg_temp.demo_incident('Security incident: Known malicious IP 203.0.113.66', r_block, NULL, 'RESOLVED', v_youssef, v_admin,
        '203.0.113.66', now() - interval '18 days 6 hours', 'ssh', 2, 'deploy', NULL, interval '1 day',
        'Address from the threat-intelligence feed. Blocked at the edge; no successful login found.', NULL);
    PERFORM pg_temp.demo_incident('Security incident: WordPress login probing', r_wp, NULL, 'RESOLVED', v_karim, v_admin,
        '198.51.100.8', now() - interval '12 days 1 hour', 'apache', 15, '/wp-login.php', 404, interval '4 hours',
        'No WordPress on this server: scanner noise. Added the address to the WAF deny list.', NULL);
    PERFORM pg_temp.demo_incident('Security incident: SSH brute force', r_ssh, NULL, 'RESOLVED', v_karim, v_admin,
        '192.0.2.201', now() - interval '9 days 3 hours', 'ssh', 7, 'oracle', NULL, interval '3 hours',
        'Dictionary attack on service accounts. fail2ban enabled on all bastions.', NULL);
    PERFORM pg_temp.demo_incident('Phishing email reported by the finance team', NULL, 'HIGH', 'IN_PROGRESS', v_sara, v_admin,
        NULL, now() - interval '7 days 5 hours', 'ssh', 0, NULL, NULL, NULL,
        'Sender domain blocked on the mail gateway. Two users reset their passwords; checking their sessions.',
        'Three employees received an invoice email with a link to a fake Microsoft 365 login page.');
    PERFORM pg_temp.demo_incident('Security incident: Secrets file probing (.env)', r_env, NULL, 'IN_PROGRESS', v_youssef, v_admin,
        '192.0.2.55', now() - interval '5 days 7 hours', 'apache', 4, '/.env', 403, NULL,
        'Refused with 403. Checking the other dotfiles exposed by the web server.', NULL);
    PERFORM pg_temp.demo_incident('Security incident: SSH brute force', r_ssh, NULL, 'IN_PROGRESS', v_karim, v_admin,
        '192.0.2.140', now() - interval '3 days 2 hours', 'ssh', 12, 'ubuntu', NULL, NULL,
        'The source is a cloud VPS. Abuse report sent to the hosting provider.', NULL);
    PERFORM pg_temp.demo_incident('Security incident: Known malicious IP 203.0.113.66', r_block, NULL, 'UNDER_REVIEW', v_sara, v_admin,
        '203.0.113.66', now() - interval '2 days 4 hours', 'apache', 3, '/', 200, NULL,
        'The address returned: three requests to the home page. Waiting for the administrator review.', NULL);
    PERFORM pg_temp.demo_incident('Security incident: SSH brute force', r_ssh, NULL, 'OPEN', v_youssef, v_admin,
        '198.51.100.77', now() - interval '20 hours', 'ssh', 6, 'admin', NULL, NULL, NULL, NULL);
    PERFORM pg_temp.demo_incident('Security incident: Path traversal to /etc/passwd', r_passwd, NULL, 'OPEN', v_karim, v_admin,
        '198.51.100.99', now() - interval '6 hours', 'apache', 3, '/cgi-bin/../../etc/passwd', 403, NULL, NULL, NULL);
    PERFORM pg_temp.demo_incident('Security incident: WordPress login probing', r_wp, NULL, 'OPEN', v_sara, v_admin,
        '203.0.113.12', now() - interval '3 hours', 'apache', 9, '/wp-login.php', 404, NULL, NULL, NULL);

    -- Ordinary traffic without incidents, over the last two weeks, so searches and the
    -- "log lines by type" chart have context.
    INSERT INTO security_log (log_type, severity, source_ip, raw_line, source, username, description, occurred_at, imported_at)
    SELECT 'LOGIN_SUCCESS', 'LOW', '10.0.0.' || (10 + g % 5),
           format('%s bastion sshd[%s]: Accepted publickey for %s from 10.0.0.%s port %s ssh2',
                  to_char((now() - g * interval '5 hours 13 minutes') AT TIME ZONE 'UTC', 'Mon DD HH24:MI:SS'),
                  5000 + g, (ARRAY['alice', 'bob', 'deploy'])[1 + g % 3], 10 + g % 5, 50000 + g),
           'SSH', (ARRAY['alice', 'bob', 'deploy'])[1 + g % 3], 'Successful SSH authentication',
           now() - g * interval '5 hours 13 minutes', now() - g * interval '5 hours 13 minutes'
    FROM generate_series(1, 60) AS g;

    INSERT INTO security_log (log_type, severity, source_ip, raw_line, source, username, description, occurred_at, imported_at)
    SELECT 'HTTP_REQUEST', CASE WHEN g % 17 = 0 THEN 'HIGH' ELSE 'LOW' END, '192.0.2.' || (20 + g % 30),
           format('192.0.2.%s - - [%s] "GET %s HTTP/1.1" %s %s "-" "Mozilla/5.0"',
                  20 + g % 30,
                  to_char((now() - g * interval '3 hours 7 minutes') AT TIME ZONE 'UTC', 'DD/Mon/YYYY:HH24:MI:SS +0000'),
                  (ARRAY['/', '/login', '/api/health', '/products'])[1 + g % 4],
                  CASE WHEN g % 17 = 0 THEN 500 ELSE 200 END, 1000 + g),
           'APACHE', NULL,
           format('HTTP %s request to %s', CASE WHEN g % 17 = 0 THEN 500 ELSE 200 END,
                  (ARRAY['/', '/login', '/api/health', '/products'])[1 + g % 4]),
           now() - g * interval '3 hours 7 minutes', now() - g * interval '3 hours 7 minutes'
    FROM generate_series(1, 100) AS g;
END;
$seed$;
