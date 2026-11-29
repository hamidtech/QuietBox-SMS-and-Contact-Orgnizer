"""Exercise Android's SMS role with synthetic messages on the CI emulator."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.aistudio.quietbox.mvtqrw"


def adb(*args):
    return subprocess.check_output(["adb", *args], text=True).strip()


def wait_for_node(value, attribute, present=True, exact=False):
    for _ in range(20):
        adb("shell", "uiautomator", "dump", "/sdcard/quietbox-ui.xml")
        root = ET.fromstring(adb("shell", "cat", "/sdcard/quietbox-ui.xml"))
        matches = (
            node for node in root.iter("node")
            if node.get(attribute, "") == value or (not exact and value in node.get(attribute, ""))
        )
        match = next(matches, None)
        if (match is not None) == present:
            return match
        time.sleep(1)
    labels = [(node.get("text"), node.get("content-desc")) for node in root.iter("node")
              if node.get("text") or node.get("content-desc")]
    raise AssertionError(f"Expected {value!r} to be {'visible' if present else 'absent'}. Screen labels: {labels}")


def wait_for_text(value, present=True, exact=False):
    return wait_for_node(value, "text", present=present, exact=exact)


def description(value):
    return wait_for_node(value, "content-desc", exact=True)


def tap(value, exact=False):
    tap_node(wait_for_text(value, exact=exact))


def bounds(node):
    return tuple(map(int, re.findall(r"\d+", node.get("bounds", ""))))


def center(node):
    left, top, right, bottom = bounds(node)
    return (left + right) // 2, (top + bottom) // 2


def tap_node(node):
    x, y = center(node)
    adb("shell", "input", "tap", str(x), str(y))


def tap_description(value):
    tap_node(description(value))


adb("install", "app/build/outputs/apk/debug/app-debug.apk")
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("Set as default SMS app", exact=True)
tap("Next", exact=True)
wait_for_text("Open QuietBox App info", exact=True)
adb("shell", "cmd", "role", "add-role-holder", "--user", "0", "android.app.role.SMS", PACKAGE)
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("No conversations yet")
adb("shell", "input", "keyevent", "KEYCODE_HOME")
launcher = wait_for_text("QuietBox", exact=True)
adb("emu", "sms", "send", "15551234567", "QuietBoxSmoke")
tap_node(launcher)
wait_for_text("Messages", exact=True)
tap("QuietBoxSmoke")
wait_for_text("15551234567", exact=True)
wait_for_text("Message", exact=True)
adb("shell", "input", "keyevent", "KEYCODE_BACK")
tap("Cleanup", exact=True)
tap("Manage individual SMS", exact=True)
tap("QuietBoxSmoke")
tap("Delete", exact=True)
wait_for_text("from your phone?")
tap("Delete", exact=True)
wait_for_text("QuietBoxSmoke", present=False)
adb("shell", "am", "force-stop", PACKAGE)
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("No conversations yet")
tap("Cleanup", exact=True)
wait_for_text("Pending deletions")
tap("Undo", exact=True)
tap("Inbox", exact=True)
wait_for_text("QuietBoxSmoke")
adb("emu", "sms", "send", "15551234567", "SecondQuietBoxSmoke")
tap("SecondQuietBoxSmoke")
wait_for_text("QuietBoxSmoke", exact=True)
wait_for_text("SecondQuietBoxSmoke", exact=True)
adb("shell", "input", "keyevent", "KEYCODE_BACK")
tap("Cleanup", exact=True)
tap("Manage individual SMS", exact=True)
original = wait_for_text("SecondQuietBoxSmoke")
left, top, right, bottom = map(int, re.findall(r"\d+", original.get("bounds", "")))
x, y = str((left + right) // 2), str((top + bottom) // 2)
adb("shell", "input", "swipe", x, y, x, y, "700")
wait_for_text("1 selected", exact=True)
tap("Select all", exact=True)
wait_for_text("2 selected", exact=True)
tap("SecondQuietBoxSmoke")
wait_for_text("1 selected", exact=True)
tap("Done", exact=True)
adb("shell", "am", "start", "-W", "-a", "android.intent.action.SENDTO", "-d", "smsto:15551234567")
x, y = center(wait_for_text("SecondQuietBoxSmoke", exact=True))
# Compose ignores a second tap before its double-tap minimum interval.
adb("shell", f"cmd input tap {x} {y}; sleep 0.10; cmd input tap {x} {y}")
description("Like sent")

header_before = bounds(wait_for_text("15551234567", exact=True))
send_before = bounds(description("Send SMS"))
tap("Message", exact=True)
adb("shell", "input", "text", "QuietBoxOutboundSmoke")
header_after = bounds(wait_for_text("15551234567", exact=True))
send_after = bounds(description("Send SMS"))
assert abs(header_before[1] - header_after[1]) <= 4, (header_before, header_after)
assert send_after[3] < send_before[3] - 80, (send_before, send_after)
wait_for_text("QuietBoxOutboundSmoke", exact=True)
tap_description("Send SMS")
wait_for_text("QuietBoxOutboundSmoke", exact=True)
wait_for_text("Sent ·")
tap_description("Back")
tap("Inbox", exact=True)
wait_for_text("Messages", exact=True)
tap_description("Settings")
wait_for_text("Settings", exact=True)
screen_width, screen_height = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
adb("shell", "input", "swipe", str(screen_width // 2), str(screen_height * 4 // 5),
    str(screen_width // 2), str(screen_height // 3), "400")
wait_for_text("About QuietBox", exact=True)
print("Android accepted the SMS role, delivered incoming SMS, persisted pending deletion and restored it with Undo, opened SENDTO, kept the composer above the keyboard, and sent a reply and double-tap like on the emulator.")
