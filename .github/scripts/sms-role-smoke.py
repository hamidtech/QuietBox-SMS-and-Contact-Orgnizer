"""Exercise Android's SMS role with synthetic messages on the CI emulator."""
import os
from pathlib import Path
import re
import shlex
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.aistudio.quietbox.mvtqrw"


def adb(*args):
    return subprocess.check_output(["adb", *args], text=True).strip()


def capture_visual(name):
    destination = os.environ.get("QUIETBOX_SCREENSHOT_DIR")
    if not destination:
        return
    try:
        target = Path(destination)
        target.mkdir(parents=True, exist_ok=True)
        image = subprocess.check_output(["adb", "exec-out", "screencap", "-p"], timeout=12)
        if not image.startswith(b"\x89PNG\r\n\x1a\n"):
            raise ValueError("emulator returned an invalid PNG")
        (target / f"{name}.png").write_bytes(image)
    except (OSError, subprocess.SubprocessError, ValueError) as error:
        print(f"Visual evidence unavailable for {name}: {error}")


def ui_root():
    adb("shell", "uiautomator", "dump", "/sdcard/quietbox-ui.xml")
    return ET.fromstring(adb("shell", "cat", "/sdcard/quietbox-ui.xml"))


def wait_for_node(value, attribute, present=True, exact=False):
    values = value if isinstance(value, tuple) else (value,)
    for _ in range(20):
        root = ui_root()
        matches = (
            node for node in root.iter("node")
            if any(node.get(attribute, "") == target or (not exact and target in node.get(attribute, ""))
                   for target in values)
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


def type_into_focused_field(value):
    for _ in range(10):
        if any(node.get("focused") == "true" and node.get("class") == "android.widget.EditText"
               for node in ui_root().iter("node")):
            adb("shell", "input", "text", value)
            return
        time.sleep(0.25)
    raise AssertionError("The SMS smoke test could not focus the editor")


def wait_for_focused_editor_text(expected):
    for _ in range(10):
        editor = next((node for node in ui_root().iter("node")
                       if node.get("focused") == "true" and node.get("class") == "android.widget.EditText"), None)
        if editor is not None and editor.get("text") == expected:
            return
        time.sleep(0.25)
    raise AssertionError(f"Expected focused editor to contain {expected!r}")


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


def tap_inbox_destination(label):
    for node in ui_root().iter("node"):
        if node.get("content-desc") == label:
            tap_node(node)
            return
    tap_description("More Inbox actions")
    tap(label, exact=True)


def scroll_to_text(label):
    for scroll_forward in (True, False):
        last_visible = None
        for _ in range(8):
            root = ui_root()
            for node in root.iter("node"):
                if node.get("text") == label and node.get("enabled") == "true":
                    left, top, right, bottom = bounds(node)
                    if bottom - top >= 16 and right > left:
                        return node
            scrollable = next((node for node in root.iter("node") if node.get("scrollable") == "true"), None)
            if scrollable is None:
                raise AssertionError(f"No scrollable Settings content while looking for {label!r}")
            visible = tuple((node.get("text"), node.get("bounds")) for node in scrollable.iter("node")
                            if node.get("text"))
            if visible == last_visible:
                break
            last_visible = visible
            left, top, right, bottom = bounds(scrollable)
            x = str((left + right) // 2)
            near_top, near_bottom = top + (bottom - top) // 4, top + (bottom - top) * 4 // 5
            start, end = (near_bottom, near_top) if scroll_forward else (near_top, near_bottom)
            adb("shell", "input", "swipe", x, str(start), x, str(end), "420")
    raise AssertionError(f"Settings item {label!r} was not reachable; visible rows: {last_visible}")


def tap_settings_item(label):
    wait_for_text("Settings", exact=True)
    tap_node(scroll_to_text(label))


def install_release(release=Path("app/build/outputs/apk/release/app-release-unsigned.apk")):
    sdk = Path(os.environ["ANDROID_HOME"])
    signers = sorted(sdk.glob("build-tools/*/apksigner"), key=lambda path: path.parent.name)
    keystore = Path.home() / ".android" / "debug.keystore"
    with tempfile.TemporaryDirectory(prefix="quietbox-smoke-") as directory:
        signed = Path(directory) / "QuietBox-smoke.apk"
        subprocess.run([
            str(signers[-1]), "sign", "--ks", str(keystore), "--ks-key-alias", "androiddebugkey",
            "--ks-pass", "pass:android", "--out", str(signed), str(release),
        ], check=True)
        adb("install", "-r", str(signed))


def verify_stable_upgrade(baseline, expected_version_code):
    def package_version():
        return adb("shell", "dumpsys", "package", PACKAGE)

    address = "12025550183"
    message = "QuietBoxUpgradeExistingSms"
    draft = "QuietBoxUpgradeExistingDraft"
    component = f"{PACKAGE}/com.example.MainActivity"

    # Use the same disposable emulator certificate for both binaries.
    # Permanent certificates are checked separately before signing delivery.
    if adb("shell", "getprop", "ro.kernel.qemu") != "1":
        raise RuntimeError("The upgrade smoke test requires a disposable Android emulator")
    adb("uninstall", PACKAGE)
    install_release(baseline)
    assert re.search(rf"versionCode={expected_version_code}\b", package_version()), "Unexpected published baseline"
    adb("shell", "cmd", "role", "add-role-holder", "--user", "0", "android.app.role.SMS", PACKAGE)
    adb("shell", "am", "start", "-W", "-n", component)
    tap("Skip", exact=True)
    wait_for_text("QuietBox", exact=True)
    adb("emu", "sms", "send", address, message)
    tap(message, exact=True)
    tap_description("Message")
    adb("shell", "input", "text", draft)
    wait_for_text(draft, exact=True)
    tap_description("Back")
    adb("shell", "am", "force-stop", PACKAGE)

    # Replace the APK with no uninstall or pm clear between versions.
    install_release()
    upgraded = re.search(r"versionCode=(\d+)\b", package_version())
    assert upgraded and int(upgraded.group(1)) > expected_version_code, "Expected a newer build than the published fixture"
    adb("shell", "am", "start", "-W", "-n", component)
    wait_for_text("QuietBox", exact=True)
    wait_for_text("Your SMS, in one inbox", exact=True, present=False)
    tap("Draft · " + draft, exact=True)
    wait_for_text(message, exact=True)
    wait_for_text(draft, exact=True)
    capture_visual("upgrade-published-draft-and-sms")
    print("Verified in-place test-key upgrade kept the SMS role, Welcome state, existing SMS and draft.")


if len(sys.argv) == 4 and sys.argv[1] == "--upgrade-from":
    verify_stable_upgrade(Path(sys.argv[2]), int(sys.argv[3]))
    sys.exit(0)
if len(sys.argv) != 1:
    sys.exit("Usage: sms-role-smoke.py [--upgrade-from BASELINE_APK VERSION_CODE]")


install_release()
adb("shell", "pm", "grant", PACKAGE, "android.permission.POST_NOTIFICATIONS")
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("Your SMS, in one inbox", exact=True)
capture_visual("01-welcome-inbox")
tap("Next", exact=True)
wait_for_text("Make space for useful messages", exact=True)
capture_visual("02-welcome-cleanup")
tap_description("Back")
wait_for_text("Your SMS, in one inbox", exact=True)
tap("Skip", exact=True)
wait_for_text("Set as default SMS app", exact=True)
adb("shell", "am", "force-stop", PACKAGE)
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("Set as default SMS app", exact=True)
wait_for_text("Your SMS, in one inbox", present=False, exact=True)

# Exercise completion on a second clean install state, then continue into SMS setup.
adb("shell", "pm", "clear", PACKAGE)
adb("shell", "pm", "grant", PACKAGE, "android.permission.POST_NOTIFICATIONS")
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("Your SMS, in one inbox", exact=True)
tap("Next", exact=True)
wait_for_text("Make space for useful messages", exact=True)
tap("Next", exact=True)
wait_for_text("Keep useful contacts close", exact=True)
capture_visual("03-welcome-contacts")
tap("Next", exact=True)
wait_for_text("Your SMS, sorted automatically", exact=True)
wait_for_text("Mobile operators", exact=True)
wait_for_text("Create a Spam rule for that sender or selected keywords.")
capture_visual("14-welcome-categories")
tap("Next", exact=True)
wait_for_text("Make the Inbox yours", exact=True)
wait_for_text("Pinned categories", exact=True)
capture_visual("20-welcome-smart-inbox")
tap("Next", exact=True)
wait_for_text("Know what stays on your device", exact=True)
wait_for_text("Continue", exact=True)
tap("Try the tutorial", exact=True)
wait_for_text("Practice in QuietBox", exact=True)
tap("Nika Test", exact=True)
wait_for_text("Switch sample number", exact=True)
tap("Switch sample number", exact=True)
wait_for_text("+1 202-555-0102", exact=True)
tap_description("Back")
tap("Lessons", exact=True)
wait_for_text("Inbox and search", exact=True)
tap("Inbox and search", exact=True)
tap("Pin the sample conversation", exact=True)
wait_for_text("Nika is pinned in the sample Inbox.")
tap_description("Exit practice")
wait_for_text("Set as default SMS app", exact=True)
tap("Next", exact=True)
wait_for_text("On some devices, an app installed from an APK needs a separate approval.")
capture_visual("04-sms-permission")
tap("Set as default SMS app", exact=True)
wait_for_text("How QuietBox uses SMS", exact=True)
wait_for_text("QuietBox does not upload your messages.")
capture_visual("16-sms-disclosure")
tap("Cancel", exact=True)
wait_for_text("Set as default SMS app", exact=True)
adb("shell", "cmd", "role", "add-role-holder", "--user", "0", "android.app.role.SMS", PACKAGE)
adb("shell", "pm", "grant", PACKAGE, "android.permission.READ_CONTACTS")
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("No conversations yet")
capture_visual("05-inbox-empty")
adb("shell", "input", "keyevent", "KEYCODE_HOME")
adb("emu", "sms", "send", "15551234567", "QuietBoxSmoke")
for _ in range(15):
    notifications = adb("shell", "dumpsys", "notification", "--noredact")
    if all(value in notifications for value in ("incoming-sms-15551234567", "QuietBoxSmoke", "Spam", "Reply", "Read")):
        break
    time.sleep(1)
else:
    raise AssertionError("QuietBox did not post an actionable notification for a regular incoming SMS")
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("QuietBox", exact=True)
tap("QuietBoxSmoke")
wait_for_text("15551234567", exact=True)
description("Message")
capture_visual("06-conversation")
adb("shell", "input", "keyevent", "KEYCODE_BACK")
tap_inbox_destination("Cleanup")
wait_for_text("Review messages", exact=True)
capture_visual("07-cleanup")
tap("Manage individual SMS", exact=True)
tap_description("Filter individual SMS")
# Wait for the actual editor before injecting keystrokes. Verify each
# prefix in the focused editor, independently of the matching SMS row.
type_into_focused_field("QuietBox")
wait_for_focused_editor_text("QuietBox")
type_into_focused_field("Smoke")
wait_for_focused_editor_text("QuietBoxSmoke")
# Manage SMS renders a single sender/body label, not a standalone body.
# Exact match prevents the search input itself from satisfying the check.
wait_for_text("15551234567 · QuietBoxSmoke", exact=True)
wait_for_text("1 matches", exact=True)
adb("shell", "input", "keyevent", "KEYCODE_BACK")
tap("Clear", exact=True)
tap("QuietBoxSmoke")
tap("Move to Trash", exact=True)
wait_for_text("Move 1 SMS to Trash?", exact=True)
tap("Move to Trash", exact=True)
wait_for_text("QuietBoxSmoke", present=False)
adb("shell", "am", "force-stop", PACKAGE)
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("No conversations yet")
tap_inbox_destination("Cleanup")
wait_for_text("Pending deletions")
tap("Undo", exact=True)
tap("Inbox", exact=True)
wait_for_text("QuietBoxSmoke")
tap("QuietBoxSmoke")
wait_for_text("15551234567", exact=True)
wait_for_text("QuietBoxSmoke", exact=True)
adb("emu", "sms", "send", "15551234567", "SecondQuietBoxSmoke")
wait_for_text("SecondQuietBoxSmoke", exact=True)
reply_x, reply_y = center(wait_for_text("SecondQuietBoxSmoke", exact=True))
adb("shell", "input", "swipe", str(reply_x), str(reply_y), str(reply_x), str(reply_y), "700")
tap("Reply with quote", exact=True)
wait_for_text("Reply to message", exact=True)
wait_for_text(("QuietBoxSmoke", "SecondQuietBoxSmoke"), exact=True)
tap_description("Remove reply quote")
# Swipe the same message toward the center without touching the navigation edge.
reply_x, reply_y = center(wait_for_text("SecondQuietBoxSmoke", exact=True))
dpi = int(re.findall(r"(?:Physical|Override) density: (\d+)", adb("shell", "wm", "density"))[-1])
screen_width = int(re.findall(r"(?:Physical|Override) size: (\d+)x\d+", adb("shell", "wm", "size"))[-1])
toward_center = 1 if reply_x < screen_width / 2 else -1
adb("shell", "input", "swipe", str(reply_x), str(reply_y),
    str(reply_x + toward_center * round(76 * dpi / 160)), str(reply_y), "480")
wait_for_text("Reply to message", exact=True)
tap_description("Remove reply quote")
tap_description("Add to message")
wait_for_text("Current location", exact=True)
tap_description("Add to message")
tap_description("Back")
tap_inbox_destination("Cleanup")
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
wait_for_node(("Love sent", "Love delivered"), "content-desc", exact=True)

# The quick actions now use a focusable floating popup, not an expanded
# header. The underlying overflow is intentionally unreachable until dismissed.
header_before_popup = bounds(wait_for_text("15551234567", exact=True))
tap("15551234567", exact=True)
quick_actions = [wait_for_text(label, exact=True) for label in ("Copy", "Category", "Spam")]
action_bounds = [bounds(node) for node in quick_actions]
assert max(rect[1] for rect in action_bounds) < min(rect[3] for rect in action_bounds), action_bounds
assert len({center(node)[0] for node in quick_actions}) == 3, action_bounds
capture_visual("contact-quick-menu")
adb("shell", "input", "keyevent", "KEYCODE_BACK")
wait_for_text("Copy", present=False, exact=True)
assert bounds(wait_for_text("15551234567", exact=True)) == header_before_popup
tap_description("More contact actions")
wait_for_text("Call", exact=True)
adb("shell", "input", "keyevent", "KEYCODE_BACK")
# The independent overflow sheet must close without opening the quick menu.
wait_for_text("15551234567", exact=True)
tap("15551234567", exact=True)
wait_for_text("Copy", exact=True)
adb("shell", "input", "keyevent", "KEYCODE_BACK")
wait_for_text("Copy", present=False, exact=True)

header_before = bounds(wait_for_text("15551234567", exact=True))
send_before = bounds(description("Send SMS"))
tap_description("Message")
type_into_focused_field("QuietBoxOutboundSmoke")
header_after = bounds(wait_for_text("15551234567", exact=True))
send_after = bounds(description("Send SMS"))
assert abs(header_before[1] - header_after[1]) <= 4, (header_before, header_after)
assert send_after[3] < send_before[3] - 80, (send_before, send_after)
wait_for_text("QuietBoxOutboundSmoke", exact=True)
tap_description("Send SMS")
wait_for_text("QuietBoxOutboundSmoke", exact=True)
# The emulator can echo an outgoing SMS into the receiving thread.
# Open the sent bubble itself instead of the first matching body.
sent_status = wait_for_node(("Sent", "Delivered"), "content-desc", exact=True)
_, status_y = center(sent_status)
message_actions = [node for node in ui_root().iter("node") if node.get("content-desc") == "Message options"]
same_row = [node for node in message_actions if bounds(node)[1] <= status_y <= bounds(node)[3]]
assert len(same_row) == 1, "Expected exactly one options button beside the outgoing delivery indicator"
tap_node(same_row[0])
tap("Message details", exact=True)
wait_for_text("Recipient", exact=True)
wait_for_text("Delivery report received", exact=True)
tap("Close", exact=True)
tap_description("Message")
adb("shell", "input", "text", "QuietBoxScheduledSmoke")
x, y = center(description("Send SMS"))
adb("shell", "input", "swipe", str(x), str(y), str(x), str(y), "700")
tap_description("Schedule SMS")
tap("OK", exact=True)
tap("OK", exact=True)
wait_for_text("Scheduled ·")
tap("Cancel", exact=True)
wait_for_text("QuietBoxScheduledSmoke", present=False)
tap_description("Back")
tap("Inbox", exact=True)
wait_for_text("QuietBox", exact=True)
tap_description("Explore categories")
wait_for_text("Search categories", exact=True)
wait_for_text("Iranian banks", exact=True)
capture_visual("17-inbox-category-explorer")
tap("Iranian banks", exact=True)
wait_for_text("No matching conversations", exact=True)
tap("All messages", exact=True)
wait_for_text("QuietBoxOutboundSmoke", exact=True)
adb("emu", "sms", "send", "30009417", "QuietBoxBankSenderSmoke")
wait_for_text("QuietBoxBankSenderSmoke", exact=True)
# The incoming SMS can show a heads-up notification over the category selector.
adb("shell", "cmd", "statusbar", "collapse")
time.sleep(7)
tap("Unread", exact=True)
tap_description("Explore categories")
tap("Iranian banks", exact=True)
wait_for_text("QuietBoxBankSenderSmoke", exact=True)
wait_for_text("QuietBoxOutboundSmoke", present=False)
tap("QuietBoxBankSenderSmoke", exact=True)
tap_description("Back")
wait_for_text("QuietBoxBankSenderSmoke", exact=True)
tap_description("Categories")
wait_for_text("Search categories", exact=True)
capture_visual("18-category-explorer")
tap("Iranian banks", exact=True)
wait_for_text("QuietBoxBankSenderSmoke", exact=True)
tap("All messages", exact=True)
wait_for_text("QuietBoxOutboundSmoke", exact=True)
# Save the category scope and reload it from the Explorer's Smart Views utility.
tap_description("Explore categories")
tap("Iranian banks", exact=True)
wait_for_text("QuietBoxBankSenderSmoke", exact=True)
tap_description("Smart views")
tap_description("Create smart view")
tap("Name", exact=True)
type_into_focused_field("BankSmokeView")
wait_for_text("BankSmokeView", exact=True)
tap("Save", exact=True)
wait_for_text("Preview BankSmokeView", exact=True)
capture_visual("19-smart-views")
adb("shell", "am", "force-stop", PACKAGE)
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
tap_description("Explore categories")
tap("Smart views", exact=True)
tap("Preview BankSmokeView", exact=True)
wait_for_text("QuietBoxBankSenderSmoke", exact=True)
wait_for_text("QuietBoxOutboundSmoke", present=False, exact=True)
tap("All", exact=True)
wait_for_text("QuietBoxOutboundSmoke", exact=True)
# Give the selected sender two messages and leave the unrelated conversation
# in the Inbox. The latest-only action must keep both of those other messages.
adb("emu", "sms", "send", "30009417", "QuietBoxLatestBankSmoke")
wait_for_text("QuietBoxLatestBankSmoke", exact=True)
adb("shell", "cmd", "statusbar", "collapse")
time.sleep(7)
x, y = center(wait_for_text("QuietBoxLatestBankSmoke", exact=True))
adb("shell", "input", "swipe", str(x), str(y), str(x), str(y), "700")
tap_description("Select conversations")
wait_for_text("1 conversation selected", exact=True)
wait_for_text("Export selected chats", present=False, exact=True)
wait_for_node("Export selected chats", "content-desc", present=False, exact=True)
tap_description("Actions")
tap("Move to Trash", exact=True)
wait_for_text("Move latest messages to Trash", exact=True)
tap("Cancel", exact=True)
wait_for_text("QuietBoxLatestBankSmoke", exact=True)
tap_description("Actions")
tap("Move to Trash", exact=True)
tap("Move latest messages to Trash", exact=True)
wait_for_text("QuietBoxLatestBankSmoke", present=False, exact=True)
wait_for_text("QuietBoxBankSenderSmoke", exact=True)
wait_for_text("QuietBoxOutboundSmoke", exact=True)
# The notice is brief by design. Check the persistent recovery action that
# remains available from Trash for the remainder of the five-minute window.
tap_inbox_destination("Settings")
tap_settings_item("Trash & verification codes")
wait_for_text("30009417", exact=True)
wait_for_text("1 SMS · ")
tap("Restore", exact=True)
wait_for_text("Trash is empty", exact=True)
tap_description("Back")
tap_description("Back")
wait_for_text("QuietBoxLatestBankSmoke", exact=True)
wait_for_text("QuietBoxOutboundSmoke", exact=True)
tap_inbox_destination("Settings")
wait_for_text("Settings", exact=True)
tap("Search settings", exact=True)
adb("shell", "input", "text", "welcome")
tap("Replay welcome", exact=True)
wait_for_text("Your SMS, in one inbox", exact=True)
tap("Skip", exact=True)
tap("Clear", exact=True)


tap_settings_item("Appearance")
tap("Theme", exact=True)
tap("Dark", exact=True)
wait_for_text("Appearance preview", exact=True)
capture_visual("08-appearance-dark")
tap_description("Back")
tap_settings_item("Message categories")
wait_for_text("Add category", exact=True)
wait_for_text("Iranian banks", exact=True)
capture_visual("09-categories-dark")
tap("Filter updates", exact=True)
wait_for_text("Refresh from GitHub", exact=True)
tap_description("Back")
tap_description("Back")
tap_settings_item("Spam & blocking")
tap("Local spam learning", exact=True)
wait_for_text("Model feedback", exact=True)
wait_for_text("0 Spam examples · 0 Clean examples", exact=True)
wait_for_text("You have no saved Spam rules from message reviews.", exact=True)
tap_description("Back")
tap("Open Cleanup", exact=True)
tap("All filter rules", exact=True)
tap_description("Back")
tap_description("Back")
wait_for_text("Spam & blocking", exact=True)
tap_description("Back")
for page, label in (
    ("Local backup", "Create local backup"),
    ("Inbox & startup", "Start screen"),
    ("Chat & reactions", "Chat background"),
    ("Trash & verification codes", "Scan old codes"),
    ("Scheduled messages", "No scheduled messages"),
):
    tap_settings_item(page)
    wait_for_text(label, exact=True)
    tap_description("Back")



tap_settings_item("Notifications")
wait_for_text("QuietBox alerts", exact=True)
tap("Category alerts", exact=True)
tap("Iranian banks", exact=True)
tap("Message preview", exact=True)
tap("Off", exact=True)
capture_visual("18-category-notification-policy")
tap("Save", exact=True)
wait_for_text("Message preview", present=False, exact=True)
adb("emu", "sms", "send", "30009417", "QuietBoxRedactedBankSmoke")
for _ in range(20):
    notification_dump = adb("shell", "dumpsys", "notification", "--noredact")
    if ("incoming-sms-30009417" in notification_dump and "New SMS" in notification_dump
            and "QuietBoxRedactedBankSmoke" not in notification_dump):
        break
    time.sleep(1)
else:
    raise AssertionError("The bank category preview override did not redact the synthetic SMS")
tap("Category alerts", exact=True)
tap("Iranian banks", exact=True)
tap("Message preview", exact=True)
tap("Inherit", exact=True)
tap("Save", exact=True)
wait_for_text("Message preview", present=False, exact=True)
tap_description("Back")
tap_settings_item("Privacy")
wait_for_text("Hide screen contents", exact=True)
tap_description("Back")
tap_settings_item("Focus & contacts")
tap("Focus Shield", exact=True)
wait_for_text("Focus Shield", exact=True)
capture_visual("10-focus-dark")
adb("shell", "input", "keyevent", "KEYCODE_BACK")
wait_for_text("Focus & contacts", exact=True)
tap("Contacts", exact=True)
wait_for_text(("Enable Local Contacts Access", "Contact Cleaner"), exact=True)
capture_visual("11-contacts-dark")
adb("shell", "input", "keyevent", "KEYCODE_BACK")
wait_for_text("Focus & contacts", exact=True)
tap_description("Back")
wait_for_text("With love ❤️ Hamid", exact=True)
tap_settings_item("About QuietBox")
wait_for_text("Privacy policy", exact=True)
wait_for_text("Check for updates", exact=True)
tap_description("Back")
tap_description("Back")
tap("Insights", exact=True)
wait_for_text("Habit Insights", exact=True)
capture_visual("12-insights-dark")
tap("Inbox", exact=True)
wait_for_text("QuietBox", exact=True)
capture_visual("13-inbox-dark")
tap("QuietBoxOutboundSmoke", exact=True)
tap_description("Message")
adb("shell", "input", "text", "QuietBoxDraftSmoke")
wait_for_text("QuietBoxDraftSmoke", exact=True)
tap_description("Back")
wait_for_text("QuietBox", exact=True)
adb("shell", "am", "force-stop", PACKAGE)
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
tap("Draft · QuietBoxDraftSmoke", exact=True)
wait_for_text("QuietBoxDraftSmoke", exact=True)
tap_description("Back")
wait_for_text("QuietBox", exact=True)
tap_inbox_destination("Settings")
tap_settings_item("Local backup")
wait_for_text("Export", exact=True)
scroll_to_text("Import")
scroll_to_text("Export")
tap("Create local backup", exact=True)
# The export actions are only available once a backup file exists. The status
# text can be below the scroll viewport on a compact emulator.
wait_for_text("Save to Files", exact=True)
wait_for_text("Share backup", exact=True)
scroll_to_text("Import backup")

# Reopening the app after the OS grants Contacts should not show permission onboarding.
adb("shell", "pm", "grant", PACKAGE, "android.permission.READ_CONTACTS")
adb("shell", "am", "force-stop", PACKAGE)
adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
wait_for_text("QuietBox", exact=True)
tap_inbox_destination("Settings")
# QA is maintained in repository tooling, not production Settings.
wait_for_text("QA checklist", present=False)
tap_settings_item("Focus & contacts")
tap("Contacts", exact=True)
wait_for_text("Contact Cleaner", exact=True)
wait_for_text("Enable Local Contacts Access", present=False)
print("Verified the incoming SMS notification with Focus alerts disabled. Verified SMS role, receive, send, delete/undo, the IME layout, selectable reactions, scheduled draft/cancel, category chips, delivery ticks, draft restoration, backup creation, and Settings navigation.")

# Multiple SMS from one source must update the same conversation notification.
adb("shell", "input", "keyevent", "KEYCODE_HOME")
adb("emu", "sms", "send", "15557654321", "QuietBox grouped first")
adb("emu", "sms", "send", "15557654321", "QuietBox grouped second")
for _ in range(15):
    notification_dump = adb("shell", "dumpsys", "notification", "--noredact")
    if all(value in notification_dump for value in ("incoming-sms-15557654321", "QuietBox grouped first", "QuietBox grouped second")) and (
        "android.messages" in notification_dump or "android.bigText" in notification_dump
    ):
        break
    time.sleep(1)
else:
    raise AssertionError("QuietBox did not update the grouped SMS notification")

# The SMS hand-off pre-fills a real editor value without requiring a Persian
# keyboard on the runner. Preserve the screenshot for wrapped RTL review.
persian = "این یک پیام فارسی آزمایشی است که در یک جمله طولانی نوشته شده تا چند خط در کادر پیام داشته باشد"
adb("shell", f"am start -W -a android.intent.action.SENDTO -d smsto:15551234567 --es sms_body {shlex.quote(persian)}")
wait_for_node("Message", "content-desc", exact=True)
wait_for_text(persian)
capture_visual("15-composer-persian")

# Exercise the release layout code with Android's actual window dimensions.
# Use the same synthetic history seeded above and restore the runner's display settings.
try:
    adb("shell", "wm", "density", "160")
    for name, size in (
        ("compact", "320x640"),
        ("large-phone", "480x900"),
        ("landscape", "700x360"),
        ("tablet", "800x1100"),
    ):
        adb("shell", "wm", "size", size)
        adb("shell", "am", "force-stop", PACKAGE)
        adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/com.example.MainActivity")
        wait_for_text("QuietBox", exact=True)
        wait_for_node("More Inbox actions" if name == "compact" else "Settings", "content-desc", exact=True)
        capture_visual(f"qa-{name}-inbox")
        tap_description("Explore categories")
        wait_for_text("Search categories", exact=True)
        capture_visual(f"qa-{name}-explorer")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        wait_for_text("QuietBox", exact=True)
        adb("shell", f"am start -W -a android.intent.action.SENDTO -d smsto:15551234567 --es sms_body {shlex.quote(persian)}")
        wait_for_node("Message", "content-desc", exact=True)
        wait_for_text(persian)
        capture_visual(f"qa-{name}-composer")
finally:
    adb("shell", "wm", "size", "reset")
    adb("shell", "wm", "density", "reset")
