# man-rush 🦖
**A Feature-Complete Desktop Game Built with Procedural Rendering & Physics Simulation**

---

## 📋 Project Overview

man-rush is a fully-featured dinosaur game built entirely in Java with custom physics simulation, procedural content generation, and pixel-perfect collision detection. The game demonstrates advanced software architecture, real-time rendering optimization, and engaging game design patterns.

**Repository**: [GitHub - man-rush](https://github.com/Chitranshu-varughese1590/man-rush)  
**Code Size**: 1,139 lines of production-quality Java  
**Build Duration**: 1-2 weeks (solo development)  
**Status**: Fully playable, local deployment ready

---

## 🎮 Gameplay Features

### Core Mechanics
- **Dynamic Physics Engine**: Custom gravity system with realistic jump arc, fall speed, and landing mechanics
- **Intelligent Obstacle Generation**: Procedural spawning with difficulty scaling; obstacles accelerate with player score
- **Multiple Obstacle Types**: Cacti variants and UFO enemies with unique collision properties
- **Particle Effects**: Custom particle system with 3 types (circles, sparks, embers) featuring physics-based decay and alpha blending
- **Invincibility Power-ups**: 3-life system with temporary invincibility frames on collision

### Visual Polish
- **Procedurally Generated Backgrounds**: Realistic cloud rendering with Perlin-noise-like seeding, parallax mountain layers
- **Day/Night Cycle**: Dynamic sky color transitions, celestial bodies (sun/moon), and realistic lighting
- **Character Animation**: Multi-frame running animation with crouch mechanics; pixel-perfect rendering
- **Screen Shake**: Impact feedback on collision with configurable intensity
- **Performance-Optimized Rendering**: Cached buffers for terrain, optimized draw calls

### Difficulty Progression
- Obstacle speed increases dynamically with score
- Speed bar UI shows current difficulty level
- High score persistence across sessions
- Progressive milestone tracking

---

## 🏗️ Technical Architecture

### Physics & Collision
```java
// Custom gravity system
velocityY += gravity;
if (playerY + height >= GROUND_Y) {
    velocityY = 0;
    onGround = true;
}

// Pixel-perfect collision detection
Rectangle playerBounds = new Rectangle(playerX + 10, playerY + 10, width - 20, height - 20);
if (playerBounds.intersects(obstacle.bounds())) {
    // Collision logic
}
```

### Particle System
- 3 particle types with independent physics
- Wind resistance (velocity decay: `vx *= 0.96f`)
- Gravity application (`vy += 0.18f`)
- Alpha fade-out with lifespan tracking

### Procedural Rendering
- **Seeded random generation** for consistent clouds/mountains across sessions
- **Parallax scrolling** at different speeds for depth perception
- **Atmospheric effects**: Cloud shadows, mountain layering, ground texture variation

### State Management
- Game states: NOT_STARTED → PLAYING → GAME_OVER → RESTART
- Event-driven input handling (KeyListener for jump/crouch)
- Timer-based update loop (60 FPS target)

---

## 🛠️ Tech Stack

| Category | Technology |
|----------|-----------|
| **Language** | Java 8+ |
| **UI Framework** | Swing (JPanel, JFrame) |
| **Rendering** | Graphics2D with custom drawing |
| **Game Loop** | Swing Timer (ActionListener) |
| **Architecture** | Object-Oriented with Inner Classes |
| **Input** | KeyListener interface |

---

## 🚀 How to Run Locally

### Prerequisites
- Java 8 or higher installed
- Terminal/Command Prompt access

### Steps
1. **Clone the repository**
   ```bash
   git clone https://github.com/Chitranshu-varughese1590/man-rush.git
   cd man-rush
   ```

2. **Compile the Java file**
   ```bash
   javac main.java
   ```

3. **Run the game**
   ```bash
   java DinoGame
   ```

4. **Game Controls**
   - **SPACE or UP ARROW**: Jump
   - **DOWN ARROW or S**: Crouch
   - **ENTER**: Restart after game over
   - **SPACE**: Start initial game

---

## 🌐 Deployment Options

### Option 1: Package as Executable JAR (Recommended)
```bash
# Create manifest
echo "Main-Class: DinoGame" > manifest.txt

# Create JAR
jar cvfe man-rush.jar DinoGame main.class manifest.txt

# Run JAR
java -jar man-rush.jar
```

### Option 2: GitHub Releases (Distribution)
1. Create JAR as above
2. Push to GitHub
3. Create release with JAR attachment
4. Users can download and run locally

### Option 3: Applet (Web Deployment - Advanced)
Convert to Java Applet or use TeaVM to compile Java → JavaScript for browser deployment (experimental).

### Option 4: Docker Containerization
```dockerfile
FROM openjdk:8
WORKDIR /app
COPY main.java .
RUN javac main.java
CMD ["java", "DinoGame"]
```

---

## 📊 STAR Method Summary

**Situation**: Built a dinosaur game clone from scratch to explore game development fundamentals and real-time rendering techniques.

**Task**: Implement a fully playable game with smooth physics, procedurally generated content, and engaging visual feedback—all in Java without external game engines.

**Action**:
- Engineered custom gravity/collision physics system for realistic character movement
- Built particle effects engine with physics-based decay and alpha blending
- Implemented procedural cloud and mountain rendering using seeded randomization
- Designed dynamic difficulty scaling with obstacle acceleration
- Optimized rendering pipeline with cached buffers and intelligent draw ordering

**Result**: Delivered feature-complete, locally playable game with 1,139 lines of production-quality code demonstrating advanced software architecture, physics simulation, and game design patterns.

---

## 🎯 Key Learning Outcomes

- ✅ Real-time game loop architecture and frame timing
- ✅ Custom physics engine implementation (gravity, velocity, collisions)
- ✅ Procedural content generation and seeded randomization
- ✅ Particle systems and visual effects
- ✅ Event-driven input handling and state management
- ✅ Graphics optimization and rendering performance

---

## 📝 Future Enhancements

- [ ] Sound effects and background music
- [ ] Power-up items (shield, speed boost)
- [ ] Multiple levels/themes
- [ ] Network multiplayer (high score leaderboard)
- [ ] Mobile touch controls
- [ ] WebAssembly deployment for browser play

---

## 👨‍💻 Author

**Chitranshu V. Varughese**  
Computer Science Engineering Student (3rd Year)  
[GitHub](https://github.com/Chitranshu-varughese1590) | [LinkedIn](https://www.linkedin.com/in/chitranshu-v-varughese-a21616330)

---

## 📄 License

MIT License - Feel free to fork, modify, and learn!

---

**Built with ❤️ and Java** 🚀
