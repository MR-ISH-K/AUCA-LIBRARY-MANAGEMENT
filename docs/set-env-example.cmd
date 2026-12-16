@echo off
REM Example only. Copy to "set-env.cmd", edit the values, and NEVER commit your copy.
REM Run it in the same CMD window before starting the backend:   set-env.cmd
set DB_PASSWORD=put-your-postgres-password-here
set JWT_SECRET=put-a-long-random-text-here-at-least-32-characters
REM Optional (defaults shown):
REM set DB_USERNAME=postgres
REM set DB_HOST=localhost
REM set DB_PORT=5432
REM set DB_NAME=auca_library
