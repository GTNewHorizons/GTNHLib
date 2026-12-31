# Rendering

Draw a shape once, store it on the graphics card, then show it at each frame. This is much faster than sending the shape
again each time with `Tessellator`.

Everything here is for the client only. Unless the text says otherwise, call it from the main thread.

For blocks, look first at [JSON models](models-and-block-states.md). They need no rendering code.

## Store a shape in a VBO

A VBO (vertex buffer object) is a shape kept in the memory of the graphics card.

```java
private IVertexArrayObject shape;

private void build() {
    DirectTessellator tessellator = TessellatorManager.startCapturingDirect();
    tessellator.startDrawingQuads();
    tessellator.addVertexWithUV(0, 0, 0, 0, 0);
    tessellator.addVertexWithUV(0, 1, 0, 0, 1);
    tessellator.addVertexWithUV(1, 1, 0, 1, 1);
    tessellator.addVertexWithUV(1, 0, 0, 1, 0);
    shape = DirectTessellator.stopCapturingToVBO(VertexBufferType.IMMUTABLE);
}

public void render() {
    if (shape == null) build();
    shape.render();
}
```

- Between start and stop, GTNHLib also captures what other code draws with `Tessellator.instance`. You can reuse existing
  drawing code without changing it.
- `IMMUTABLE` is for a shape that never changes. It is the right choice most of the time.
- When you no longer need the shape, call `shape.delete()`. Otherwise its memory stays in use until the game closes.

## Load an .obj model

```java
IVertexArrayObject model = WavefrontVBOBuilder.compileToVBO(new ResourceLocation("mymod", "models/turbine.obj"));
```

It gives you a VBO, so `render()` is fast. Load it once and keep it.

## Use a shader

```java
ShaderProgram shader = new ShaderProgram("mymod", "shaders/glow.vert.glsl", "shaders/glow.frag.glsl");
int time = shader.getUniformLocation("time");

shader.use();
GL20.glUniform1f(time, seconds);
shape.render();
ShaderProgram.unbind();
```

The files are in `assets/mymod/shaders/`. Create the program once. Always call `unbind()` after you draw. Otherwise the
shader also changes what the game draws next.

## Draw an item with several layers

Implement `ItemWithTextures` on your item, and return the layers from back to front:

```java
@Override
public IItemTexture[] getTextures(ItemStack stack) {
    return new IItemTexture[] { new ItemTexture(baseIcon, RGBColor.WHITE), new ItemTexture(gemIcon, gemColor) };
}
```

Then register it on the client: `TexturedItemRenderer.register(MyItems.wand);`

## Draw from another thread

`Tessellator.instance` is not safe outside the main thread. Call `TessellatorManager.get()` in your code instead. It
returns the right tessellator for the current thread. This matters in block renderers, because Angelica can run them on
several threads.
