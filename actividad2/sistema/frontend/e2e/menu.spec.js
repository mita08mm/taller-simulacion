import { test, expect } from '@playwright/test'

// Menú del panel en tres partes: Resultados (tableros), Herramientas y Administración
test.describe('Menu principal', () => {
  test('tiene las secciones separadas', async ({ page }) => {
    await page.goto('/')
    const menu = page.locator('.n-menu')
    for (const grupo of ['Titulados', 'Empleadores', 'Herramientas', 'Administración']) await expect(menu.getByText(grupo, { exact: true })).toBeVisible()
    for (const nombre of ['Panorama general', 'Análisis', 'Reporte', 'Preguntas de la encuesta', 'Respuestas', 'Importar y exportar']) {
      await expect(menu.getByText(nombre, { exact: true })).toBeVisible()
    }
  })

  test('ningún ítem del menú muestra un código tipo "2.1.2"', async ({ page }) => {
    await page.goto('/')
    await expect(page.locator('.n-menu')).not.toContainText(/\d\.\d\.\d/)
  })

  test('un filtro reduce las respuestas analizadas', async ({ page }) => {
    await page.goto('/#/analisis')
    await page.locator('.selector .n-base-selection').click()
    await page.keyboard.type('Género')
    await page.keyboard.press('Enter')
    await page.keyboard.press('Escape')
    await page.getByText('+ Filtro').click()
    await page.locator('.n-popover .n-base-selection').click()
    await page.keyboard.type('situación laboral')
    await page.keyboard.press('Enter')
    await page.locator('.n-popover .n-checkbox').nth(1).click()
    await page.getByRole('button', { name: 'Aplicar' }).click()
    await expect(page.locator('.conteo')).toContainText('de 148 respuestas')
    await expect(page.locator('.conteo')).not.toContainText('148 de 148')
  })
})
