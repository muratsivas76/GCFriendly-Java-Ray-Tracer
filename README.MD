# 🎨 Murat Java Ray Tracer

> *Pure Java, Zero Dependencies, Garbage-Friendly*

## 📖 Overview

**Murat Java Ray Tracer** is a hobbyist, open-source ray tracer written entirely in **pure Java**. It was developed as a personal learning project to explore computer graphics, ray tracing algorithms, and Java performance optimization. The project is not intended for production use but serves as an experimental sandbox for rendering techniques, material design, and procedural texturing.

---

## ✨ Features

- **100% Pure Java** – No external libraries, no native dependencies. Runs anywhere Java 6+ is supported.
- **No Lambdas** – Compatible with Java 6–8, avoiding modern syntax for maximum compatibility.
- **Garbage-Friendly Design** – Hot paths (render loops) are optimized to be **zero-allocation** where possible, reducing GC pressure.
- **100+ Material Types** – Procedural textures including checkerboard, marble, wood grain, fractal noise, dielectric, glass, metal, and many more.
- **Multiple Light Types** – Ambient, point, directional, spot, area, sphere, tube, projector, bioluminescent, and more.
- **Customizable Scenes** – Load scenes from plain text files or export/import geometry via **OBJ format**.
- **CSG Support** – Union, intersection, and difference operations (experimental).
- **Animation Support** – Basic keyframe animation for shapes and lights.
- **Swing GUI** – User-friendly interface for scene loading, rendering, and export.

---

## 📂 Project Structure

```
src/
├── net/murat/
│   ├── shape/       # Primitives: Sphere, Box, Plane, Torus, Cone, Mesh, CSG, etc.
│   ├── material/    # 100+ material types (checkerboard, marble, dielectric, texture, etc.)
│   ├── light/       # Light sources: point, directional, spot, area, projector, etc.
│   ├── math/        # Vector3, Point3, Matrix4, Ray, Intersection, AABB, BVH
│   ├── lovert/      # Camera, Scene, RayTracer (core renderer)
│   ├── gui/         # Swing-based GUI, scene parser, utilities
│   └── util/        # Color, noise, text utilities
```

---

## 🚀 Getting Started

### Prerequisites
- **Java 8** or higher (Java 8 recommended)
- No external dependencies required

### Build & Run

```bash
# Clone the repository
git clone https://github.com/yourusername/GCFriendly-Java-Ray-Tracer.git
cd GCFriendly-Java-Ray-Tracer

# Make the build script executable
chmod +x build.sh

# Build and run
./build.sh
```

The build script will:
1. Clean old compiled classes
2. Compile all Java sources (Java 8 compatible)
3. Package everything into `bin/guijtracer.jar`
4. Launch the GUI application

### Manual Build

```bash
# Compile
javac -source 1.8 -target 1.8 -encoding UTF-8 \
      -sourcepath src -cp obj -g -proc:none -nowarn -O -d obj \
      src/net/murat/gui/MuratRayTracerGUI.java

# Package JAR
jar cmf MANIFEST.MF bin/guijtracer.jar -C obj . -C . src *.java *.sh

# Run
java -jar bin/guijtracer.jar
```
---

## 📜 Scene File Format

Scenes are defined in plain text files with a simple syntax:

```
Camera mainCamera {
    position = P(0.00, 1.00, 5.00);
    lookAt = P(0.00, 0.00, -5.00);
    fov = 60.0;
}

Renderer Settings {
    width = 800;
    height = 600;
    backgroundColor = 0xFF0000FF;
}

MuratPointLight point {
    position = P(2.00, 5.00, 2.00);
    color = 0xFFFFFFFF;
    intensity = 1.0;
}

Sphere sphere {
    radius = 2.0;
    transform = translate(0.000, 0.500, 0.000);
    material = BrunostCheeseMaterial {
        cheeseColor = 0xFFD2691E;
        caramelColor = 0xFFFFA500;
        caramelAmount = 0.5;
    };
}
```

---

## 🛠️ Technologies & Tools

This project was developed with the assistance of AI tools:

| Tool | Role |
|------|------|
| **DeepSeek** | Code generation, optimization suggestions |
| **Google Gemini** | Architecture discussions |
| **Claude** | Algorithm explanations |
| **ChatGPT** | Debugging and problem-solving |

---

## ⚠️ Known Issues & Limitations

| Issue | Description |
|-------|-------------|
| **CSG Operations** | Union, intersection, and difference work inconsistently, especially with complex geometries. |
| **Mesh Transform** | Mesh shapes cannot be reliably transformed after loading. Transformations may be lost or misapplied. |
| **TorusKnot Mesh** | Mesh generation produces degenerate triangles (`f 1 1 2`). Use ray marching instead. |
| **Dielectric Material** | Full dielectric (glass/refraction) behavior is not perfectly rendered. Some artifacts may appear. |
| **Focus / GUI Bug** | After rendering, the mouse may not click text fields. **Right-clicking** on the GUI resets focus and resolves the issue. |
| **Performance** | Ray marching shapes (Torus, TorusKnot) are significantly slower than analytic shapes. |

---

## 🖼️ Sample Renders

Sample renders are available in the `images/` directory:
- `images/*.png
---

## 🤝 Contributing

This is a personal hobby project, but contributions are welcome! If you'd like to help improve it:

1. Fork the repository.
2. Create a branch for your fix/feature.
3. Submit a pull request with a clear description of your changes.

Areas that need attention:
- CSG implementation (accuracy and performance)
- Mesh transformation and persistence
- TorusKnot mesh generation
- Dielectric material refinement

---

## 📄 License

This project is licensed under the **GNU General Public License v3.0**.

You are free to:
- Use, modify, and distribute this software
- Use it for personal or commercial purposes (with proper attribution)

You must:
- Disclose the source code of any derivative works
- License derivatives under the same GPLv3 terms
- Include the original copyright and license notices

See the [LICENSE](LICENSE) file for full details.

---

## 🙏 Acknowledgments

- **Murat iNAN** – Creator and maintainer
- **AI tools** – DeepSeek, Google Gemini, Claude, and ChatGPT for their invaluable assistance during development
- The **open-source community** – For inspiring and enabling projects like this
- All contributors and testers who helped improve the project

---

## 📬 Contact

For questions, suggestions, or feedback:
- Open an issue on GitHub
- Contact the maintainer directly

---

*Happy Ray Tracing!* 🎨✨
