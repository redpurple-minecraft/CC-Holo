package sh.lem.ccholo.objects.renderers

import net.neoforged.api.distmarker.Dist
import net.neoforged.api.distmarker.OnlyIn
import sh.lem.ccholo.canvas.CanvasRootClient
import sh.lem.ccholo.objects.BaseObject


interface BaseObjectRenderer<T : BaseObject> {
  /**
   * Draw this object
   *
   * @param obj The object to draw
   * @param root The canvas root
   * @param ctx The rendering context supplying pose stack and buffer source
   */
  fun draw(obj: T, root: CanvasRootClient, ctx: CanvasRenderContext)
}
