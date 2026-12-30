# Bubble Break: Requirements

**Wireframes:** https://claude.ai/artifact/1u5vWE5p3MNCS5HQK7n8eR?sk=WYm7Z4b8U_m47nhHc630OA#page-dcb81aee8d83

Replace every placeholder in square brackets, and delete the brackets. This document decides what the game does, for your team and for every agent session.

## The Game

**Brief:** Bounce and Break

**Name:** Bubble Break

**Rule twist:** The ball goes faster every two bricks.

**How one game plays:** The game starts when the player presses any button. The ball projects upwards and lands back on the pad to bounce back up.
The player gets three lives. If the ball hits the bottom of the screen a life is lost. A game over prompt will show after all three lives are lost.


## Our Team's Decisions

[An answer to every item the brief's **Your team decides** line leaves open. With a proposal, answer every choice the approved proposal leaves open. Add one line for each decision.]

- **Target Layout:** 12 block in a row and 8 rows in total.
- **The Scoring:** 50 points per brick. Multiplier adds .1 every four bricks.
- **Field Behavior:** Bricks stay still and break on collision. The ball bounces off any object like wall and brick. 
- The pad is moved horizontally by button.

## The Look

[How each thing on the screen is drawn with Java 2D shapes and colors, since the game uses no image files. Add one line for each thing on the screen.]

- **Bricks:** Bricks are rectangles but are multi colored.
- ** The Ball:** The ball will be blue colored like a bubble.

## Controls

[Every key or mouse action, and what it does.]

| Key or mouse action | What it does |
|---------------------|--------------|
| Any Key | Starts the game |
| Left and right arrow key |  moves the paddle |

## Core

[The brief's Core list, or your approved proposal's, written for your game. Number each item, and say what the player sees when it works. "Lives" becomes how many lives the player starts with, what loses one, and what the screen shows when one is lost.]

- **C1. Paddle Control:** Paddle moves horizontally left and right.
- **C2. Ball motion and bounce:** Ball stays within the field and does not go out of bounds. It gets faster every two block collision.
- **C3. Grid of targets with collision:** When a brick gets hit it disapears.
- **C4. Lives:** When the ball passes the paddle you lose a life.
- **C5. Field clear:** If you break all the bricks you get a message that says "WINNER".
- If you lose all the the lives then it will say "GAME OVER"

## Stretch

[Your picks from the brief's Stretch options, or from the rated Stretch ideas of your approved proposal, in ranked order with the item your team most wants first. Give each its rating from 1 to 3. Rank enough items that your team will not run out of work if Core is done early. Mark any item that is not among those options with **(needs approval)**, because it is approved or turned down at the Sprint 0 review.]

### S1. Targets that take several hits (rating 3)

Bricks in the top two rows start with a reinforced outline. The first hit cracks a reinforced brick and bounces the ball back. The second hit breaks it and releases bubbles. All other bricks break on the first hit.

- **Model.** `BubbleBreakModel` gives the top two rows two hit points per brick and the other rows one. Each distinct ball contact removes one hit point and causes a rebound. A continuous overlap counts as one contact, and a frame that hits two bricks can damage both. Only the final hit removes the brick, awards points, and advances the combo, multiplier, and speed-up counters. Damage persists after a lost life. A new game restores the starting layout and hit points, and clearing every brick still triggers `WINNER`.
- **Interface.** Add `maxHits` and `hitsRemaining` to the immutable `BubbleBreakGame.Brick` record. `Snapshot.bricks()` includes every brick with at least one hit remaining. Update the `advanceFrame` contract to cover damage and destruction, and publish both through the existing `PROPERTY_STATE` event. Give `FakeGame` snapshots examples of both reinforced and cracked bricks.
- **View.** `BoardPanel` passes brick durability to `OceanArt`, which draws the reinforced outline or crack over the existing row color. `OceanScene` detects removed bricks by their fixed grid position so a change in hit points leaves the brick visible without triggering a break burst.

### S2. Falling Power-ups (rating 2)

Every fifth brick destroyed releases a falling drop. The drops cycle through these effects in order. Catch one with the paddle to activate it for five seconds of play. Missed drops fall off the board, and losing a life clears all drops and active effects.

| Drop | Color and icon | Effect |
| --- | --- | --- |
| Wide paddle | Green with a horizontal double arrow | Widens the paddle from 100 to 150 pixels. |
| Fast paddle | Green with a lightning bolt | Increases paddle movement speed to 1.5× normal. |
| Fast ball power-down | Red with a ball and speed lines | Doubles the ball's current speed. If S4 is enabled, it affects every ball in play, including balls created while the effect is active. |

- **Model.** Spawn a drop at the destroyed brick, move it down each playing frame, and remove it when caught or when it leaves the field. Track 300 playing frames per active effect. Catching the same type refreshes its timer, and different effects can run together. Clamp the paddle within the walls when its width changes. Apply the ball power-down as a temporary multiplier on top of normal speed progression, so expiration restores the speed earned through brick breaks. The doubled speed still needs collision checks that prevent the ball from skipping through bricks or the paddle. Clear active effects and falling drops on life loss or a new game, and restart the drop sequence only on a new game.
- **Interface.** Add an immutable list of falling drops with type, position, and bounds to `Snapshot`. Use the existing `Paddle.width()` to report the active width. Document spawning, catching, and expiration in `advanceFrame` and publish visible changes through `PROPERTY_STATE`. Include examples of both drop colors and a widened paddle in `FakeGame`.
- **View.** `BoardPanel` draws each drop at its snapshot position. `OceanArt` uses green for power-ups and red for the power-down, with a distinct icon for each effect. Draw the paddle using its current snapshot width.

### S3. Layout Loaded from level files (rating 2)

The game opens with the usual full grid by default. Launching with a different level file lets the player play that brick pattern. Restarting restores the selected pattern.

- **Model.** Load and validate an eight-row, twelve-column text layout once at startup. Use `#` for a brick and `.` for an empty cell, and require at least one brick. Bundle the current full grid as the default layout. Build each new game from the loaded pattern, applying S1 durability by row when enabled. Award `WINNER` when all bricks in the loaded pattern are destroyed.
- **Interface.** Document that `BubbleBreakGame` starts and restarts with the configured layout. `Snapshot.bricks()` supplies the occupied cells through their existing bounds and row values. Have `FakeGame` demonstrate a sparse layout in its ready snapshot.
- **View.** Let `BubbleBreakApp` accept an optional level-file path at launch. If the file is missing, unreadable, or invalid, show an error identifying the file and the problem before opening the game window. `BoardPanel` draws the bricks supplied by the snapshot.

### S4. Several balls at once (rating 1)

Every tenth brick destroyed splits the ball that broke it into two when only one ball is in play. The balls travel in different directions. Play continues as long as either ball stays in the field.

- **Model.** Track position and velocity per ball and cap play at two active balls. On a split, launch the second ball at an offset angle and begin moving it on the next frame. Resolve collisions per ball and award points once per destroyed brick. Remove each ball that reaches the bottom. Lose one life only when the last ball leaves, and reset to one ball on the paddle for the next launch. Clearing the board takes precedence if the final brick and ball are lost in the same frame.
- **Interface.** Replace the nullable `Snapshot.ball()` with an immutable `Snapshot.balls()` list. Document one resting ball in `READY` and `LIFE_LOST`, one or two active balls in `PLAYING`, and an empty list in `GAME_OVER`. If the final brick breaks, the `WINNER` snapshot shows the balls still in the field. Give each ball a stable ID for tracking across frames and demonstrate two active balls in `FakeGame`.
- **View.** Update `BoardPanel` to draw every ball in the snapshot. Track trails by ball ID in `OceanScene` so each trail follows its own ball. Show the life-lost prompt only when the model enters `LIFE_LOST` after the final ball drops.

## Open Questions

[Questions the agent raised about this document, with your team's answer to each, or a note that the choice does not matter to your team.]

-

1. Window size: How big is the play field in pixels? Is it fixed or resizable? Brick size, paddle speed and ball speed all depend on this. Field size is 800 x 600 pixels and is fixed.
2. Tech stack: Which Java version and UI toolkit (Swing, AWT or JavaFX)? What is the build tool, and what are the package and main class names? Does not matter right now.
3. Ball launch: What are the initial speed and launch direction? Is it straight up or at an angle? Does the ball start on the paddle? It starts at the paddle and got go straight up or at an angle.
4. Speedup rule: How much faster does the ball get each time? Is it a fixed amount or a percentage? Is there a maximum speed? Does the count reset when a life is lost?The ball goes  10 percent faster every two bricks. There is a max speed and the speed resets after game over.
5. Paddle behavior: What are its size and speed? Does it move continuously while a key is held? Does it stop at the walls? Does the hit position change the bounce angle, or is the bounce a plain reflection?mThe paddle is 100 × 15 pixels, moves at 7 pixels per frame using the arrow keys, stops at the walls, and changes the ball's bounce angle depending on where it hits.
6. Brick collision: How does the ball bounce off a brick's top, side and corner? What happens if it hits two bricks in one frame? Does that count as one collision or two for the speedup?The ball bounces off brick sides and tops, and if it hits two bricks in one frame, both count as destroyed.
7. Losing a life: Is the trigger the ball passing the paddle or reaching the bottom edge (the doc says both)? After a life is lost, does the ball reset and wait for a keypress, or relaunch automatically? What does the player see?A life is lost when the ball reaches the bottom of the screen, and the ball resets on the paddle until the player launches it again.
8. Start and end screens: Does "any button" include the mouse and the arrow keys? What do "WINNER" and "GAME OVER" look like? Can the player restart from them?Any key starts or restarts the game, with a WINNER screen when all bricks are destroyed and a GAME OVER screen when all lives are lost.
9. Scoring math: Does the multiplier start at 1.0 and rise to 1.1 after four bricks? Does it apply to the 50-point base? Does it reset on a lost life? Should score be an integer or a decimal, to avoid floating-point problems?Each brick is worth 50 points, the multiplier starts at 1.0 and increases by 0.1 every two bricks, and the score resets when a new game starts.
10. Brick colors: What rule makes bricks "multi colored" (per row, random, or a fixed palette)? The doc also doesn't say what color the paddle, background and text are.Each row has a different color (red, orange, yellow, green, cyan, blue, purple, and pink). The backgroung will be white and the ball will be blue.
