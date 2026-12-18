"""Consistent API response envelope builders."""

from __future__ import annotations

from typing import Any


def success_response(message: str, data: Any = None) -> dict[str, Any]:
    """Build a standard success response dictionary."""
    return {
        "success": True,
        "message": message,
        "data": data,
    }


def error_response(
    message: str,
    error_code: str,
    details: list[Any] | None = None,
) -> dict[str, Any]:
    """Build a standard error response dictionary."""
    return {
        "success": False,
        "message": message,
        "error_code": error_code,
        "details": details if details is not None else [],
    }
