const formatter = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' })

export const formatCurrency = (amount: number) => formatter.format(amount)
