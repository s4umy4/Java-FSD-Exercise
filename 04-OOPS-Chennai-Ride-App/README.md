# Chennai Ride App — Core Java 17

A deterministic, console-based ride-hailing simulation for Chennai. It models Bike, Auto, Cab Economy and Cab Premium rides using Java 17 and in-memory domain objects.

## Requirements

- JDK 17 or later (`java -version`, `javac -version`)
- No frameworks, external libraries, database or web server

## Build, run and verify

On Windows, run `build.bat` from this folder. On macOS/Linux, run:

```bash
chmod +x build.sh
./build.sh
```

Both scripts compile UTF-8 sources with Java 17, run the 12-scenario demonstration and `SelfCheck`, and save the complete run to `output.txt`. The scripts also create `out/` and `sources.txt`.

To compile and run manually:

```text
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 --release 17 -d out @sources.txt
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp out com.ridehailing.app.ChennaiRideApp
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp out com.ridehailing.check.SelfCheck
```

`SelfCheck` currently runs 55 deterministic checks and exits with a non-zero status if any check fails.

## Implemented scenarios

The simulated day demonstrates fare estimates for all four vehicle types, a Wallet happy path, long-trip captain filtering, late cancellation, a five-minute no-show, OTP retries and lockout, destination changes, UPI failure and Cash retry, cash-dues matching, the FIRSTRIDE night fare, ratings/leaderboards/flagging, and end-of-day earnings reconciliation.

## Business-rule defaults

The supplied HTML guide says the separate assignment PDF contains exact policies and worked examples. That PDF was not supplied, so these explicit defaults are used for otherwise-unspecified rules; replace them if the handout specifies different values:

- Peak periods are 08:00–10:59 and 17:00–20:59, with a 1.5x fare multiplier. Night is 23:00–04:59, with a 20% fee on the fare after surge.
- The first three waiting minutes are free; each additional minute costs ₹1. GST is 5% after discounts and on carried fees.
- `FIRSTRIDE` is valid only for a customer's first paid ride, applies at most ₹50, and only when the trip subtotal exceeds ₹50.
- The platform commission is 20% of the discounted trip fare before GST. Captain earnings are the remainder. For Cash collections, commission, GST and carried fees are added to the captain's dues.
- Cancellation after captain assignment and customer no-show after five minutes each incur a ₹50 fee, carried to the customer's next paid trip.
- Matching requires an available, unflagged captain with a compatible vehicle, an in-area trip within the captain's preferred distance, and (for Cash) dues no greater than ₹500. A captain is flagged after at least three ratings averaging below 3.0, or at least five offers with an acceptance rate below 20%. Dispatch stops after three rejections.

Vehicle rates and speed assumptions are defined in the vehicle classes. Fare and tax amounts use the `Money` value object backed by `BigDecimal`.

## Package layout

- `model/common`: money, locations, Chennai place constants and service-area rules.
- `model/vehicle`: vehicle hierarchy, rate card and travel-time calculations.
- `model/user`: customer wallet/coupons, captain lifecycle, dues and ratings.
- `model/ride`: ride state machine, timeline, payment state and itemized fare receipt.
- `model/payment`: Cash, UPI and Wallet implementations of `Payable`.
- `model/exception`: checked business exceptions for ride, matching and payment boundaries.
- `service`: fare calculation, matching, ride orchestration, notifications, earnings and leaderboard.
- `app`: deterministic 12-scenario simulated day.
- `check`: standalone self-check runner.

## Exception policy

Invalid arguments and invalid in-memory state transitions use unchecked `IllegalArgumentException` and `IllegalStateException`. Expected business failures crossing service boundaries use the checked `RideAppException` hierarchy, such as `NoEligibleCaptainException`, `PaymentProcessingException` and `RideLifecycleException`.

## OOP concept map

| Concept | Implementation |
|---|---|
| Encapsulation | Private domain fields; ride state changes through transition methods |
| Abstract classes | `User`, `Vehicle`, `Cab` |
| Interfaces and dynamic dispatch | `Payable` implementations passed to `PaymentService` |
| Hierarchical and multilevel inheritance | `User` → `Customer`/`Captain`; `Vehicle` → `Cab` → Cab variants |
| Composition and aggregation | Captain owns a vehicle; rides refer to customer and captain |
| Immutability | `Money`, `Location` and `FareReceipt` |
| Polymorphism | Vehicle fare/speed methods and payment implementations |
| Custom exceptions | Checked service-boundary exceptions plus unchecked validation/state exceptions |

## Submission

Submit `src/`, this README, both build scripts and the generated `output.txt` in a zip named `<RollNo>_ChennaiRideApp.zip`. Do not include `out/` or compiled `.class` files.
