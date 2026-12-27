# Microlife BP A6 PC – USB protocol (as implemented in Tlakopis)

This document describes how Tlakopis talks to the **Microlife BP A6 PC / BP A6 PC AFIB** blood pressure monitor.
It is based on the open-source work of [joergmlpts/blood-pressure-monitor](https://github.com/joergmlpts/blood-pressure-monitor)
(`bpm_usb.py`, MIT) and [phako/bpm](https://github.com/phako/bpm) (`analyze.py`, "Cycle Data Specification"),
and was verified against a real BP A6 PC AFIB in December 2026. Implementation:
[`core/.../microlife/MicrolifeProtocol.kt`](../core/src/main/kotlin/hr/tlakopis/core/microlife/MicrolifeProtocol.kt)
(pure Kotlin, unit-tested with a fake device) and
[`desktop/.../DeviceImport.kt`](../desktop/src/main/kotlin/hr/tlakopis/desktop/DeviceImport.kt) (hid4java).

All example values below are invented.

## Transport
- USB HID, vendor ID `0x04B4`, product ID `0x5500` (Cypress USB-serial bridge). No driver needed on Windows.
- 8-byte reports in both directions. Byte 0: low nibble = number of payload bytes that follow (0–7). Bytes 1–7: payload.
- Longer messages are split into chunks of 7 bytes. A read with no data within the timeout means "message complete".
- The monitor answers only while it shows the "PC" link screen (it switches on when the cable is plugged in).
  The original Microlife software must be closed, otherwise the device is busy.

## Commands
A command is the 4 bytes `12 16 18 <cmd>` sent in one report.

| Cmd | Meaning | Response |
|---|---|---|
| `0x22` | Read all stored measurements ("cycles") | ACK + ASCII payload + checksum |
| `0x24` | Read user ID and firmware/version string | ACK + ASCII payload + checksum |
| `0x27` | Set date and time | ACK, then host sends the argument (see below) |

### Response framing
`0x06` (ACK), then an ASCII payload, then 2 uppercase hex characters = sum of the payload bytes mod 256.
Tlakopis verifies the checksum and retries the whole command (up to 15 times) on a timeout or mismatch.

### Measurement payload (`0x22`)
| Hex chars | Content |
|---|---|
| 0–3 | Number of records, hex |
| 4–7 | Unknown |
| 8–31 | User ID, ASCII encoded as hex (12 characters) |
| 32… | Records, 32 hex characters each |

Each record:

| Chars | Content |
|---|---|
| 0–9 | Date/time as decimal digits `yyMMddHHmm` (year = 2000 + yy) |
| 10–15 | Unknown – likely flags (AFIB, IHB, MAM average). Tlakopis stores them raw. |
| 16–23 | 32-bit word (hex): `sys = w & 0x3FF`, `dia = (w >> 10) & 0x3FF`, `pulse = (w >> 20) & 0x3FF` |
| 24–31 | Unknown (according to phako's spec a repetition of the BP data) |

Example (invented): `2612241930` + `000000` + `04414886` + `00000000` → 24.12.2026 19:30, word `0x04414886` →
sys = 134, dia = 82, pulse = 68.

### Set date and time (`0x27`)
1. Send `12 16 18 27`, wait for a single `0x06`.
2. Build 40 bytes in BCD: month, day, century (20), year (yy), hour, minute, second, then 33 zero bytes.
3. Send them as **lowercase** hex ASCII followed by a 2-character lowercase hex checksum (sum of the ASCII bytes mod 256),
   in 7-byte chunks. Tlakopis then reads the clock back via a normal download to confirm.

## What is not known
- **Battery level:** neither source documents a command for it, and Tlakopis deliberately does not send undocumented
  commands to a medical device. If you know one, please open an issue.
- Meaning of record characters 10–15 / 24–31 (AFIB/MAM flags) and the second user's memory on two-user models.
  Tlakopis → Postavke → "Spremi sirove podatke" saves a raw dump that helps decode them.

## Duplicate handling in Tlakopis
The full 32-character record is stored with each imported reading. A record is skipped on later downloads if the same
raw record exists, if a reading with the same time and values exists, or if the user deleted it (tombstone table).
Year corrections (e.g. 2049 → 2026 after a wrong clock) are stored as rules and applied to future downloads too.
