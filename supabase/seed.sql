select vault.create_secret('http://kong:8000/functions/v1/send-push', 'send_push_url');
select vault.create_secret('local-send-push-secret', 'send_push_secret');
