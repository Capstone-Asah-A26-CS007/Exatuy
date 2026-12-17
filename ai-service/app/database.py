"""Small, request-scoped MySQL connection factory for feedback reads."""

from __future__ import annotations

from .config import settings


def connect_mysql():
    import pymysql

    return pymysql.connect(
        host=settings.mysql_host,
        port=settings.mysql_port,
        user=settings.mysql_user,
        password=settings.mysql_password,
        database=settings.mysql_database,
        charset="utf8mb4",
        cursorclass=pymysql.cursors.DictCursor,
        connect_timeout=3,
        read_timeout=5,
        write_timeout=5,
        autocommit=False,
    )
