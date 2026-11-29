"""Exercise Android's SMS role with synthetic messages on the CI emulator."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.aistudio.quietbox.mvtqrw"


def adb(*args):
    return subprocess.check_output(["adb", *args], text=True).strip()


def wait_for_text(value, present=True, exact=False):
    for _ in range(20):
        adb("shell", "uiautomator", "dump", "/sdcard/quietbox-ui.xml")
        root = ET.fromstring(adb("shell", "cat", "/sdcard/quietbox-ui.xml"))
        matches = (
            node for node in root.iter("node")
            if node.get("text", "") == value or (not exact and value in node.get("text", ""))
        )
        match = next(matches, None)
        if (match is not None) == present:
            return match
        time.sleep(1)
    labels = [node.get("text") for node in root.iter("node") if node.get("text")]
    raise AssertionError(f"Expected {value!r} to be {'visible' if present else 'absent'}. Screen labels: {labels}")


def tap(value, exact=False):
    tap_node(wait_for_text(value, exact=exact))


def tap_node(node):
    left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds", "")))
    adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))


def tap_description(value):
    adb("shell", "uiautomator", "dump", "/sdcard/quietbox-ui.xml")
    root = ET.fromstring(adb("shell", "cat", "/sdcard/quietbox-ui.xml"))
    tap_node(next(node for node in root.iter("node") if node.get("content-desc") == value))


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
wait_for_text("15551234567", exact=True)
tap("Message", exact=True)
adb("shell", "input", "text", "QuietBoxOutboundSmoke")
wait_for_text("QuietBoxOutboundSmoke", exact=True)
tap("Send SMS", exact=True)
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
print("Android accepted the SMS role, delivered incoming SMS, persisted pending deletion and restored it with Undo, opened SENDTO, and sent an SMS on the emulator.")
