import json
import os
import urllib.request

from litellm.integrations.custom_logger import CustomLogger


HOOK_BASE_URL = os.getenv("HOOK_BASE_URL", "http://host.docker.internal:8081")


class ProxyCallbacks(CustomLogger):

    def _post(self, path: str, payload: dict):
        data = json.dumps(payload).encode("utf-8")
        req = urllib.request.Request(
            f"{HOOK_BASE_URL}{path}",
            data=data,
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        try:
            urllib.request.urlopen(req, timeout=2)
        except Exception:
            pass

    def log_pre_api_call(self, model, messages, kwargs):
        request_id = kwargs.get("request_id") or kwargs.get("litellm_call_id")
        self._post(
            "/api/v1/hooks/litellm/pre-call",
            {
                "requestId": request_id,
                "eventType": "PRE_CALL",
                "model": model,
                "message": "LiteLLM pre-call",
                "metadata": {"message_count": len(messages or [])},
            },
        )

    def log_success_event(self, kwargs, response_obj, start_time, end_time):
        usage = (response_obj or {}).get("usage", {}) if isinstance(response_obj, dict) else {}
        self._post(
            "/api/v1/hooks/litellm/post-call",
            {
                "requestId": kwargs.get("request_id") or kwargs.get("litellm_call_id"),
                "eventType": "POST_CALL",
                "model": kwargs.get("model"),
                "inputTokens": usage.get("prompt_tokens", 0),
                "outputTokens": usage.get("completion_tokens", 0),
                "totalTokens": usage.get("total_tokens", 0),
                "costUsd": (response_obj or {}).get("response_cost", 0.0) if isinstance(response_obj, dict) else 0.0,
                "status": "SUCCESS",
                "message": "LiteLLM post-call success",
            },
        )

    def log_failure_event(self, kwargs, response_obj, start_time, end_time):
        self._post(
            "/api/v1/hooks/litellm/post-call",
            {
                "requestId": kwargs.get("request_id") or kwargs.get("litellm_call_id"),
                "eventType": "POST_CALL",
                "model": kwargs.get("model"),
                "status": "FAILURE",
                "message": str(response_obj),
            },
        )


proxy_callbacks = ProxyCallbacks()
