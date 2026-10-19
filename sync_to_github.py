#!/usr/bin/env python3
"""Publish the current main branch to the configured local Git remote."""
import subprocess
import sys


def git(*args):
    return subprocess.run(["git", *args], check=True, text=True, capture_output=True).stdout.strip()


def main():
    branch = git("rev-parse", "--abbrev-ref", "HEAD")
    if branch != "main":
        raise SystemExit("请先在 main 分支提交，再执行同步")
    if git("status", "--porcelain"):
        raise SystemExit("工作区存在未提交修改，请先提交")
    head = git("rev-parse", "HEAD")
    remote = git("remote", "get-url", "origin")
    subprocess.run(["git", "push", "origin", "main:main"], check=True)
    print("同步完成: {}@{} -> {}".format(branch, head[:12], remote))


if __name__ == "__main__":
    try:
        main()
    except subprocess.CalledProcessError as exc:
        sys.stderr.write((exc.stderr or str(exc)) + "\n")
        raise SystemExit(exc.returncode)
