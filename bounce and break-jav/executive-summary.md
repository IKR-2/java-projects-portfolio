# Executive Summary

TCSS 305 Group Project: Bubble Break (AI Agent Track), Autumn 2026

Fill in one sprint section each sprint. Leave earlier sprints' entries as they are, so the file covers the whole project.

The file has room for five members. Delete the lines for members your team does not have, here and in every sprint section.

Demo Link: https://github.com/UWT-TCSS305-A26/gp-ai-04/blob/sprint3/Final%20Project%20Demo.mp4

## Team Members

- Gangjun (Keiukas)
- Isaiah (IKR-2)
- Viet Hoang (hoangviet2)
- [Member 4 name] ([GitHub username])
- [Member 5 name] ([GitHub username])

## Meeting Agenda

https://docs.google.com/document/d/1TWkSY0F5VlLP0oIU5Gf1XdwqIHEV8ryJWI1HREl8cAA/edit?tab=t.0

https://docs.google.com/document/d/1FI_VBhwJ8uVdz7eoZwlPD18K7zmqd4atyTruCozZrwc/edit?tab=t.0

https://docs.google.com/document/d/1Acpt61bsvy9TuCf4tR3fOWVvNN2gv9mevfyVVHUlR7c/edit?tab=t.0

## AI Commits

Every commit the agent makes has a message that starts `[ai]`. Each sprint's AI disclosure lists the files an agent wrote, and this command lists every file changed in an `[ai]` commit:
[ai] Add CLAUDE.md with project guidance for agent sessions
```text
git log --grep='^\[ai\]' --name-only --format= | sort -u
```

A false disclosure is an academic integrity matter.

---

## Sprint 0

### Sprint 0 Contributions

[Two to three paragraphs for each member, describing what they worked on, what they learned, and how they supported the team.]

Isaiah Ramos: I contributed to Sprint 0 by participating in team discussions and helping establish the requirements for our Bubble Break game. I helped discuss the game's mechanics, including the paddle controls, ball movement, scoring system, and lives. I also shared my programming strengths and weaknesses with my teammates.

During this sprint, I learned more about planning a game before starting to code and how important it is to communicate with my team. I also realized that Java syntax is an area I need to improve. I plan to keep practicing my programming skills and help my team throughout the development of the project. 

Gangjun Lee: I contributed to Sprint 0 by participating in the teams discussion to establish the foundations of our Bubble Break game. I helped to create the branches in our github repository, and made sure branches were correctly merged. I also added to our discussion of our core game mechanics such as, how the field looks and behaves as well as general ball and paddle movement. 

During this sprint, I learned what it meant to plan out and develop a game with a group using github. I wasn't sure how we were going to work as a group, as this was my first time working with one on a cs project. I also learned how vital communication was, as your code doesn't  automatically update to reflect what your groupmates did. 

Viet Hoang:** I contributed to Sprint 0 by participating in team discussions and helping establish the requirements for our Bubble Break game.

During this sprint, I didn't talk a lot but I was learnt a lot about how to plan the project by learning from my teamate

**[Member 4 name]:**

**[Member 5 name]:**

### Sprint 0 Comments

N/A

**Shared `CLAUDE.md` or personal `CLAUDE.local.md`:Shared CLAUDE.md or personal CLAUDE.local.md: Our team decided that shared project rules, coding requirements, and Git commit rules belong in the shared CLAUDE.md. Personal preferences and instructions will go in each member's own CLAUDE.local.md file.

### Sprint 0 AI Disclosure

**Tools and models:** Claude V2.1.322

**Files an agent wrote in whole or in part: During Sprint 0, our team used Claude Code to generate and edit CLAUDE.md, our project instruction file. Claude Code was also used to ask questions about our game requirements to help identify missing details and clarify decisions. The team discussed and made the final game design decisions.


[ai] Add CLAUDE.md with project guidance for agent sessions


---

## Sprint 1

### Sprint 2 Pairs

- **Model pair:** Isaiah
- **View pair:** Gangjun
- **Floater (team of five):** Viet Hoang

### Sprint 1 Contributions

[What each member contributed to Sprint 1, as in Sprint 0.]

Isaiah Ramos: I contributed to Sprint 1 by participating in the team meeting via discord to talk about our roles of the assignment.
I did the requirement 1: Wireframes in Claude Design. I read through the designing screens with Claude Design.
After I put in a prompt in Claude to make a claude design canvas for every screen it desgins.

As a team we looked at the different screens and decided the design we wanted. I made the design look more like the theme of our game.
The theme is underwater with the different colors of the blocks.
I put the link to the design into requirments.ms then exported it at html into design.wireframes.

Gangjun Leee: I contributed to sprint 1 by completing requirement 2 of the sprint 1 requirements. I "created" the system diagram to 
show the model, the view, the interface between them, and how the game moves using an AI agent. I also contributed further towards 
the discussion of our game. 

During this sprint I learned just how important it was to work towards a vision in a group. Creating the diagram as well as the 
wireframe really helps to move your team towards an end product. I realize just how important the planning phase is now. 

**Viet Hoang**

**[Member 4 name]:**

**[Member 5 name]:**

### Sprint 1 Comments

None.

**Changes to `CLAUDE.md`: NO changes to Claude.md

### Sprint 1 AI Disclosure

**Tools and models:** Claude 2.1.332.

**Files an agent wrote in whole or in part:** [List them, from the `[ai]` commits.]
669d65c [ai] Add CLAUDE.md with project guidance for agent sessions
9d8f2d9 [ai] Add CLAUDE.md with project guidance for agent sessions
09e87bf [ai] Add CLAUDE.md with project guidance for agent sessions
9b11f47 [ai] Add Bubble Break system diagram
161cd64 [ai] Add Bubble Break wireframes as a linked HTML file
[ai] Show Observer pattern in system diagram
---

## Sprint 2

### Sprint 2 Contributions

[What each member contributed to Sprint 2, with each member's pair named.]

**Isaiah(model pair, floater]):Worked on Requirement 1 by deciding what events the model needs to send to the view, what information each event should contain, and which methods will trigger them. This will help the model and view communicate properly when the game updates. I also looked over Requirement 2 to understand what was needed, but another team member completed it. I reviewed Requirements 6 and 7 to understand how we will connect the model and view, test the game, and review each other's code. I also helped keep track of what still needs to be done for Sprint 2.**

**Gangjun(view pair) Worked on requirement 2, by creating a fake model for the agent run against. This allowed for requirement 5 to be created, as it gives back enough state for every board to be created. I also worked on requirement 5, and created all the necessary boards for the game. This included the start, playing, lifelost, gameover, and winner panels. After all the requirements had been fulfilled, I went and tested the game. I suggested that we reduce the ball speed multiplier, as it made the game nearly impossible to win.**

**Viet Hoang (model, floater test): Worked on requirement 3,4. I create test against the interface. Morevover, I decied some changes in the game core rules**

**[Member 4 name] ([model pair, view pair, or floater]):**

**[Member 5 name] ([model pair, view pair, or floater]):**

### Sprint 2 Comments

The ball was moving way too fast then expceted so we had to make sure the ball was moving at a pace which was actually playabel.

**Interface changes:** [Any interface change this sprint, with the change request that approved it. Say "none" if there were none.]

### Sprint 2 AI Disclosure

**Tools and models:** Claude Code v2.1.336

**Files an agent wrote in whole or in part:**

- dd71435 [ai] Specify PROPERTY_STATE notification rules and paddle behavior in BubbleBreakGame Javadocs
- 684a317 [ai] Add FakeGame wireframe model
- da2a3f9 [ai] Add Swing game-over panel
- 87dce15 [ai] Add Swing start panel
- 3d711c9 [ai] Add Swing playing panel
- 66d6f7d [ai] Add Swing life-lost panel
- f21edee [ai] Add Swing winner panel
- 71d80bb [ai] Label model tests with the Core requirement they cover
- 5e59821 [ai] Add BubbleBreakApp launcher
- 47f6b02 [ai] Slow the ball so the paddle can always catch it

---

## Sprint 3

### Sprint 3 Contributions

[What each member contributed to Sprint 3, with each member's cross pair named.]

Isaiah (Finish Core/ Interface changes):Completed the remaining core gameplay features and made interface improvements to ensure the game was functional and user-friendly. Helped fix gameplay issues, including ball reset speed and speed cap, and tested the game to make sure everything worked as expected.

Gangjun(Stretch requirements): Outlined all the stretch specifications and made sure they were compliant to me and my 
teammates vision of the game. After that I implemented the stretch requirements and did a quick run through and made sure
they worked as intended. I also made changes to the specifications after the output was unsatisfactory. 

Viet Hoang(Tester and art feedback): I was the tester of this project. I reviewed all the game, played and give feed back about the fps on Mac.

**[Member 4 name] ([cross pair]):**

**[Member 5 name] ([cross pair]):**

### Sprint 3 Comments

To change the level layout, set diamond or reef as the run configuration. 

### Stretch Items

[Which Stretch items shipped, which did not, and why. Use the S numbers from `design/requirements.md`.]

- **Shipped:** S1, S2, S3, S4. We were able to ship all the stretch requirement, as claude is able to implement these changes 
quickly and efficiently. We also thought it was important we implement these stretch features to enrich the 
gameplay experience.


### Sprint 3 AI Disclosure

**Tools and models:** Claude Code v2.1.346

**Files an agent wrote in whole or in part:** Files an agent wrote in whole or in part: 3d4f034 2026-12-13 IKR-2 [ai] Document Stretch drops and brick durability in the interface; add tests 95e5fd0 2026-12-13 IKR-2 [ai] Document Stretch drops and brick durability in the interface; add tests 4e794bc 2026-12-10 IKR-2 [ai] Restyle Bubble Break with an underwater arcade look (visual prompt) ef0ead5 2026-12-06 IKR-2 [ai] List Sprint 2 AI commits and files in the executive summary 47f6b02 2026-12-06 IKR-2 [ai] Slow the ball so the paddle can always catch it 8d59b5b 2026-12-04 IKR-2 [ai] Merge branch 'ai/fake-game' into sprint2 af7dad2 2026-12-04 IKR-2 [ai] Launch BubbleBreakApp on FakeGame for Sprint 2 76d76a0 2026-12-04 IKR-2 [ai] Merge branch 'ai/fake-game' into sprint2 5e59821 2026-12-04 IKR-2 [ai] Add BubbleBreakApp launcher 71d80bb 2026-12-04 IKR-2 [ai] Label model tests with the Core requirement they cover f21edee 2026-12-01 keiukas [ai] Add Swing winner panel 66d6f7d 2026-12-01 keiukas [ai] Add Swing life-lost panel 3d711c9 2026-12-01 keiukas [ai] Add Swing playing panel 87dce15 2026-12-01 keiukas [ai] Add Swing start panel da2a3f9 2026-12-01 keiukas [ai] Add Swing game-over panel 684a317 2026-12-01 keiukas [ai] Add FakeGame wireframe model 6722012 2026-12-01 IKR-2 [ai] Merge branch 'sprint1' into sprint2 dd71435 2026-12-01 IKR-2 [ai] Specify PROPERTY_STATE notification rules and paddle behavior in BubbleBreakGame Javadocs 9db997b 2026-11-30 IKR-2 Merge pull request #9 from UWT-TCSS305-A26/sprint1 (matched, see note) 2304e0d 2026-11-30 IKR-2 [ai] Split view listeners, expand Paddle, add model-view interaction to system diagram 85fe4f4 2026-11-29 Viet Hoang [ai] Draft BubbleBreakGame model-view interface 885be64 2026-11-29 IKR-2 [ai] Show Observer pattern in system diagram 9b11f47 2026-11-25 keiukas [ai] Add Bubble Break system diagram 161cd64 2026-11-24 IKR-2 [ai] Add Bubble Break wireframes as a linked HTML file 669d65c 2026-11-22 IKR-2 [ai] Add CLAUDE.md with project guidance for agent sessions 09e87bf 2026-11-18 cfb3 [ai] Add CLAUDE.md with project guidance for agent sessions 9d8f2d9 2026-11-22 IKR-2 [ai] Add CLAUDE.md with project guidance for agent sessions

