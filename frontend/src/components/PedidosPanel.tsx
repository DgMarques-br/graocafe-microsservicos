import { useMemo, useState } from 'react'
import { Pressable, StyleSheet, Text, View } from 'react-native'
import { brl, quando } from '../format'
import { cor, fonte } from '../theme'
import type { Item, NovoPedido, Pedido } from '../types'
import { Badge } from './Badge'
import { Banner } from './Banner'
import { BotaoExcluir } from './BotaoExcluir'
import { Button } from './Button'
import { Card } from './Card'
import { Field } from './Field'
import { Skeleton } from './Skeleton'

const MAX_QTD = 50

type Props = {
  itens: Item[]
  pedidos: Pedido[]
  cache: boolean
  carregando: boolean
  atendente: string | null
  onCriar: (p: NovoPedido) => Promise<boolean>
  onRemover: (id: string) => Promise<boolean>
  onInvalido: (msg: string) => void
}

/** Monta um pedido com vários itens (cada um com sua quantidade) e lista o histórico. */
export function PedidosPanel({ itens, pedidos, cache, carregando, atendente, onCriar, onRemover, onInvalido }: Props) {
  const [cliente, setCliente] = useState('')
  // itemId -> quantidade; ausente = não está no pedido.
  const [carrinho, setCarrinho] = useState<Record<string, number>>({})
  const [salvando, setSalvando] = useState(false)

  const disponiveis = useMemo(() => itens.filter((i) => i.disponivel), [itens])
  // Só conta o que ainda está disponível (o cardápio pode ter mudado depois de escolher).
  const escolhidos = disponiveis.filter((i) => (carrinho[i.id] ?? 0) > 0)
  const unidades = escolhidos.reduce((n, i) => n + carrinho[i.id], 0)
  const estimado = escolhidos.reduce((t, i) => t + i.preco * carrinho[i.id], 0)
  const recentes = useMemo(() => [...pedidos].sort((a, b) => b.criadoEm.localeCompare(a.criadoEm)), [pedidos])

  function mudar(id: string, delta: number) {
    setCarrinho((c) => {
      const q = Math.min(MAX_QTD, Math.max(0, (c[id] ?? 0) + delta))
      const { [id]: _, ...resto } = c
      return q > 0 ? { ...resto, [id]: q } : resto
    })
  }

  async function criar() {
    const nome = cliente.trim() || atendente || ''
    if (!nome || escolhidos.length === 0) return onInvalido('Informe o cliente e escolha ao menos um item do cardápio.')
    setSalvando(true)
    const ok = await onCriar({ cliente: nome, itens: escolhidos.map((i) => ({ itemId: i.id, quantidade: carrinho[i.id] })) })
    if (ok) { setCliente(''); setCarrinho({}) }
    setSalvando(false)
  }

  return (
    <Card titulo="Pedidos" subtitulo={`${pedidos.length} ${pedidos.length === 1 ? 'pedido no histórico' : 'pedidos no histórico'}`}>
      {cache && (
        <Banner tipo="cache" titulo="Dados do cache" texto="O serviço de pedidos está temporariamente indisponível. O histórico pode estar desatualizado." />
      )}

      <View style={st.form}>
        <Field label="Cliente" placeholder={atendente ? `Padrão: ${atendente}…` : 'Nome do cliente…'} value={cliente} maxLength={80} onChangeText={setCliente} />

        <Text style={st.rotulo}>Itens do pedido</Text>
        {disponiveis.length === 0 ? (
          <Text style={st.vazio}>Cadastre um item disponível no cardápio para começar.</Text>
        ) : (
          <View role="list" aria-label="Itens do pedido" style={st.opcoes}>
            {disponiveis.map((i) => {
              const q = carrinho[i.id] ?? 0
              return (
                <View key={i.id} role="listitem" style={[st.opcao, q > 0 && st.opcaoOn]}>
                  <View style={st.opcaoInfo}>
                    <Text style={st.opcaoNome} numberOfLines={2}>{i.nome}</Text>
                    <Text style={st.opcaoPreco}>{brl(i.preco)}</Text>
                  </View>
                  <Passos nome={i.nome} quantidade={q} onMudar={(d) => mudar(i.id, d)} />
                </View>
              )
            })}
          </View>
        )}

        <View style={st.rodape}>
          <Text style={st.resumo} aria-live="polite">
            {unidades === 0 ? 'Nenhum item escolhido' : `${unidades} ${unidades === 1 ? 'unidade' : 'unidades'} · ${escolhidos.length} ${escolhidos.length === 1 ? 'item' : 'itens'}`}
          </Text>
          <View style={st.total}>
            <Text style={st.rotulo}>Total estimado</Text>
            <Text style={st.totalValor}>{brl(estimado)}</Text>
          </View>
        </View>
        <View style={st.botoes}>
          <Button label="Criar pedido" carregando={salvando} disabled={escolhidos.length === 0} onPress={() => void criar()} />
          {escolhidos.length > 0 && !salvando && (
            <Button label="Limpar seleção" variante="secundario" onPress={() => setCarrinho({})} />
          )}
        </View>
      </View>

      {carregando && pedidos.length === 0 ? (
        <Skeleton />
      ) : recentes.length === 0 ? (
        <Text style={st.vazio}>Nenhum pedido ainda.</Text>
      ) : (
        <View role="list">
          {recentes.map((p) => (
            <View key={p.id} role="listitem" style={st.pedido}>
              <View style={st.info}>
                {p.itens.map((l) => (
                  <View key={l.itemId} style={st.linhaPedido}>
                    <Text style={st.pedidoNome} numberOfLines={2}>{l.quantidade}× {l.nomeItem}</Text>
                    {p.itens.length > 1 && <Text style={st.subtotal}>{brl(l.subtotal)}</Text>}
                  </View>
                ))}
                <Text style={st.meta}>{p.cliente} · {quando(p.criadoEm)}</Text>
                <Badge label="Confirmado no cardápio" tom="ok" />
              </View>
              <View style={st.acoes}>
                <Text style={st.totalPedido}>{brl(p.total)}</Text>
                <BotaoExcluir alvo={`pedido de ${p.cliente}`} onConfirmar={() => onRemover(p.id)} />
              </View>
            </View>
          ))}
        </View>
      )}
    </Card>
  )
}

/** − quantidade + de um item. Em 0 o item fica fora do pedido. */
function Passos({ nome, quantidade, onMudar }: { nome: string; quantidade: number; onMudar: (delta: number) => void }) {
  const menos = quantidade <= 0
  const mais = quantidade >= MAX_QTD
  return (
    <View style={st.stepper}>
      <Pressable role="button" aria-label={`Diminuir ${nome}`} disabled={menos} onPress={() => onMudar(-1)} style={[st.passo, menos && st.passoOff]}>
        <Text style={st.passoTxt} aria-hidden>−</Text>
      </Pressable>
      <Text style={st.qtdValor} aria-label={`${quantidade} de ${nome}`}>{quantidade}</Text>
      <Pressable role="button" aria-label={`Aumentar ${nome}`} disabled={mais} onPress={() => onMudar(1)} style={[st.passo, mais && st.passoOff]}>
        <Text style={st.passoTxt} aria-hidden>+</Text>
      </Pressable>
    </View>
  )
}

const st = StyleSheet.create({
  form: { gap: 12 },
  rotulo: { fontFamily: fonte.corpo, fontSize: 13, fontWeight: '600', color: cor.suave },
  vazio: { fontFamily: fonte.corpo, fontSize: 15, color: cor.suave, paddingVertical: 8 },
  opcoes: { gap: 8 },
  opcao: { minHeight: 56, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12, paddingLeft: 14, paddingRight: 8, paddingVertical: 6, borderRadius: 12, borderWidth: 1, borderColor: '#A8B3AE', backgroundColor: '#FFFFFF' },
  opcaoOn: { borderColor: cor.acao, borderWidth: 2, backgroundColor: cor.acaoFundo },
  opcaoInfo: { flex: 1, minWidth: 0, gap: 2 },
  opcaoNome: { fontFamily: fonte.corpo, fontSize: 15, fontWeight: '600', color: cor.tinta },
  opcaoPreco: { fontFamily: fonte.corpo, fontSize: 14, color: cor.suave, fontVariant: ['tabular-nums'] },
  rodape: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'flex-end', justifyContent: 'space-between', gap: 16 },
  resumo: { fontFamily: fonte.corpo, fontSize: 14, color: cor.suave },
  botoes: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  stepper: { flexDirection: 'row', alignItems: 'center', gap: 4 },
  passo: { width: 40, height: 40, borderRadius: 10, borderWidth: 1, borderColor: '#A8B3AE', backgroundColor: '#FFFFFF', alignItems: 'center', justifyContent: 'center', cursor: 'pointer' },
  passoOff: { opacity: 0.4, cursor: 'auto' },
  passoTxt: { fontSize: 20, color: cor.tinta, fontFamily: fonte.corpo },
  qtdValor: { minWidth: 30, textAlign: 'center', fontFamily: fonte.corpo, fontSize: 17, fontWeight: '700', color: cor.tinta, fontVariant: ['tabular-nums'] },
  total: { gap: 2, alignItems: 'flex-end' },
  totalValor: { fontFamily: fonte.titulo, fontSize: 28, fontWeight: '700', color: cor.tinta, fontVariant: ['tabular-nums'] },
  pedido: { flexDirection: 'row', alignItems: 'flex-start', justifyContent: 'space-between', gap: 12, paddingVertical: 12, borderTopWidth: 1, borderTopColor: cor.borda },
  info: { flex: 1, minWidth: 0, gap: 4 },
  linhaPedido: { flexDirection: 'row', justifyContent: 'space-between', gap: 8 },
  pedidoNome: { flexShrink: 1, fontFamily: fonte.corpo, fontSize: 16, fontWeight: '600', color: cor.tinta },
  subtotal: { fontFamily: fonte.corpo, fontSize: 14, color: cor.suave, fontVariant: ['tabular-nums'] },
  meta: { fontFamily: fonte.corpo, fontSize: 13, color: cor.suave },
  acoes: { alignItems: 'flex-end', gap: 8 },
  totalPedido: { fontFamily: fonte.corpo, fontSize: 16, fontWeight: '700', color: cor.tinta, fontVariant: ['tabular-nums'] },
})
