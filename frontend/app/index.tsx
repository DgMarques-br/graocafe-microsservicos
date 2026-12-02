import { Redirect } from 'expo-router'
import { ScrollView, StyleSheet, View } from 'react-native'
import { Banner } from '../src/components/Banner'
import { CardapioPanel } from '../src/components/CardapioPanel'
import { PedidosPanel } from '../src/components/PedidosPanel'
import { SessaoBar } from '../src/components/SessaoBar'
import { Skeleton } from '../src/components/Skeleton'
import { useGraoCafe } from '../src/hooks/useGraoCafe'
import { useSessao } from '../src/hooks/useSessao'
import { cor } from '../src/theme'

/** Rota protegida: só o atendente logado vê o balcão; visitante vai para /login. */
export default function Home() {
  const { sessao, verificando, sair } = useSessao()

  // Também é o que o export estático grava no HTML: a decisão acontece no navegador, com o cookie.
  if (verificando) {
    return (
      <View style={[st.fundo, st.verificando]}>
        <View style={st.caixa}>
          <Skeleton linhas={3} />
        </View>
      </View>
    )
  }
  if (!sessao?.autenticado || !sessao.nome) return <Redirect href="/login" />

  return <Balcao atendente={sessao.nome} onSair={sair} />
}

function Balcao({ atendente, onSair }: { atendente: string; onSair: () => Promise<void> }) {
  const g = useGraoCafe()

  return (
    <ScrollView style={st.fundo} contentContainerStyle={st.pagina}>
      <SessaoBar atendente={atendente} onSair={onSair} />

      <View role="main" style={st.conteudo}>
        {g.indisponivel && (
          <Banner
            tipo="indisponivel"
            titulo="Serviço temporariamente indisponível"
            texto={`${g.indisponivel} Tente novamente em instantes.`}
            acao={{ label: 'Tentar novamente', onPress: () => void g.recarregar() }}
          />
        )}
        {g.erro && (
          <Banner tipo="erro" titulo="Algo deu errado" texto={g.erro} acao={{ label: 'Fechar aviso', onPress: g.fecharErro }} />
        )}

        {/* Duas colunas no desktop, uma no celular: só layout flex, sem medir a tela em JS. */}
        <View style={st.colunas}>
          <View style={st.coluna}>
            <CardapioPanel itens={g.itens} cache={g.cache.itens} carregando={g.carregando} onCriar={g.criarItem} onRemover={g.removerItem} onInvalido={g.avisar} />
          </View>
          <View style={st.coluna}>
            <PedidosPanel
              itens={g.itens}
              pedidos={g.pedidos}
              cache={g.cache.pedidos}
              carregando={g.carregando}
              atendente={atendente}
              onCriar={g.criarPedido}
              onRemover={g.removerPedido}
              onInvalido={g.avisar}
            />
          </View>
        </View>
      </View>
    </ScrollView>
  )
}

const st = StyleSheet.create({
  fundo: { flex: 1, backgroundColor: cor.fundo },
  verificando: { justifyContent: 'center', alignItems: 'center', padding: 16 },
  caixa: { width: '100%', maxWidth: 440 },
  pagina: { paddingBottom: 56 },
  conteudo: { width: '100%', maxWidth: 1152, alignSelf: 'center', padding: 16, paddingTop: 24, gap: 16 },
  colunas: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'flex-start', gap: 20 },
  coluna: { flexGrow: 1, flexShrink: 1, flexBasis: 440, minWidth: 0 },
})
