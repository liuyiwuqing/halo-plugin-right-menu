import { rsbuildConfig } from '@halo-dev/ui-plugin-bundler-kit/rsbuild'
import { pluginSass } from '@rsbuild/plugin-sass'
import tailwindcss from '@tailwindcss/postcss'
import Icons from 'unplugin-icons/rspack'
import type { RsbuildConfig } from '@rsbuild/core'
import type { AtRule, Plugin as PostcssPlugin } from 'postcss'

const PLUGIN_ID = 'right-menu'
const PLUGIN_LAYER = `halo-plugins.${PLUGIN_ID}`

/**
 * 将 Tailwind v4 生成的全局内部变量与嵌套层收敛到插件命名空间：
 * - `--tw-*` 重命名为 `--right-menu-tw-*`，避免与宿主及宿主 Tailwind 产物冲突
 * - 嵌套的 `@layer` 提升为 `halo-plugins.right-menu.*` 顶层子层
 * - 移除依赖 `*` 选择器的旧浏览器属性 fallback（现代浏览器由 @property 提供初值）
 */
const pluginIsolation: PostcssPlugin = {
  postcssPlugin: 'halo-plugin-isolation',
  Once(root) {
    root.walkDecls((decl) => {
      if (decl.prop.startsWith('--tw-')) {
        decl.prop = decl.prop.replace(/^--tw-/, `--${PLUGIN_ID}-tw-`)
      }
      if (decl.value.includes('--tw-')) {
        decl.value = decl.value.replace(/--tw-/g, `--${PLUGIN_ID}-tw-`)
      }
    })
    root.walkAtRules('property', (rule) => {
      rule.params = rule.params.replace(/--tw-/g, `--${PLUGIN_ID}-tw-`)
    })

    root.walkAtRules('layer', (rule) => {
      if (rule.params.trim() !== 'properties') return
      if (rule.nodes) {
        const hasFallbackRule = rule.nodes.some(
          (node) =>
            node.type === 'atrule' &&
            node.name === 'supports' &&
            node.nodes?.some(
              (inner) => inner.type === 'rule' && inner.selector.trim().startsWith('*'),
            ),
        )
        if (hasFallbackRule) {
          rule.remove()
          return
        }
      }
      rule.params = `${PLUGIN_LAYER}.properties`
    })

    // 提升嵌套 @layer（例如 utilities 内部的子层）。
    let changed = true
    while (changed) {
      changed = false
      root.walkAtRules('layer', (rule) => {
        if (!rule.nodes) return
        const nested: AtRule[] = []
        rule.each((node) => {
          if (node.type === 'atrule' && node.name === 'layer' && node.nodes) {
            nested.push(node)
          }
        })
        if (!nested.length) return
        changed = true
        let anchor = rule
        for (const child of nested) {
          const hoisted = child.clone()
          hoisted.params = `${rule.params.trim()}.${hoisted.params.trim()}`
          child.remove()
          anchor.after(hoisted)
          anchor = hoisted
        }
      })
    }
  },
}

// postcss 与 tailwind 的类型声明来自不同副本，显式放宽以避免递归类型比较栈溢出。
// eslint-disable-next-line @typescript-eslint/no-explicit-any
const postcssPlugins: any[] = [tailwindcss() as any, pluginIsolation as any]

export default rsbuildConfig({
  manifestPath: '../src/main/resources/plugin.yaml',
  format: 'esm',
  targetHaloVersion: '2.28.0',
  rsbuild: {
    resolve: {
      alias: {
        '@': './src',
      },
    },
    plugins: [pluginSass()],
    tools: {
      rspack: {
        plugins: [Icons({ compiler: 'vue3' })],
      },
      postcss: {
        postcssOptions: {
          plugins: postcssPlugins,
        },
      },
    },
  },
}) as RsbuildConfig
