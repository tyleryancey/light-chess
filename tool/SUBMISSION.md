# Chess — v1 Tool Library submission notes

## Defense paragraph (game-first)

> Chess is a complete game that works with the radios off: finite matches
> against a computer opponent, three quiet difficulty levels, no network, no
> permissions, no accounts, no feed — a shelf-mate to Sudoku. Every game ends
> by checkmate, stalemate, draw, or resignation, and finished games settle
> into a small archive. The computer opponent is honest and labeled — it is
> a small search over a hand-written evaluation, never called "AI," with no
> hints and no analysis. The board is a monochrome canvas with original
> drawn piece glyphs. There is nothing to configure: color and level are
> chosen when a game is created, and that is the entire flow.

(The correspondence pitch stays out of the v1 submission; it arrives with the
v2 update and its own defense text, per the charter.)

## Facts the reviewer can verify

- `permissions = []` in `lighttool.toml` — the tool requests nothing.
- No network code anywhere in `tool/src/main` (v1 has no `net/` package,
  no Ktor import, no endpoint strings).
- No accounts, no names, no notifications, no timers, no streaks, no sounds.
- Piece glyphs are original geometric line art drawn in code
  (`ui/game/PieceGlyphs.kt`) — nothing lifted from any existing chess set.
- Difficulty levels are named Gentle / Fair / Strong. No ELO claims anywhere.
- Every game state is rebuilt by replaying the stored move list; kill and
  relaunch mid-game or mid-think resumes cleanly (verified on LP3 hardware,
  2026-07-24). The Strong level answers in 1.3–1.7 s on the LP3.

## Question for the Developer Program (send before submitting)

> Once a tool is approved, do feature updates go through the full vetting
> process again, or a lighter review? Chess v1 is a complete offline
> single-player game; a planned v2 update adds correspondence play between
> two Light Phones (moves only — no chat, no presence, one move per day)
> through a small self-hostable relay, which would add the INTERNET
> permission. Whether that update is a quiet revision or effectively a
> resubmission decides how we stage it.

## Submission checklist

- [x] `permissions = []` confirmed
- [x] `versionName` semver (`1.0.0`), `versionCode` 1
- [x] Glyph pass on the actual LP3 panel (cells ≈ 5.7 mm, all six pieces legible)
- [x] Full board flow, resign, archive, kill/relaunch verified on LP3
- [ ] Full game to a finish against each of Gentle / Fair / Strong (hands-on)
- [ ] Developer Program answer on update re-vetting received
- [ ] Confirm the expected `serverPackage` value in submitted builds (repo
      default is the emulator package; devices use `com.lightos` — does the
      build server override it?)

## SDK feedback worth passing along

- Auto-rotate is enabled by default on the LP3 and `lighttool.toml` offers no
  orientation lock; a rotation recreates the activity and resets the
  in-memory navigation stack to the initial screen (persisted state is safe,
  but mid-game users get bounced to the games list). An orientation field in
  the tool manifest would fix this for every tool at once.
