import Testing

@testable import OtoGyn

@MainActor
private final class CounterViewModel: MviViewModel<Int, CounterIntent, CounterEffect> {
    init() {
        super.init(initialState: 0)
    }

    override func onIntent(_ intent: CounterIntent) {
        switch intent {
        case .increment:
            setState { $0 += 1 }
        }
    }
}

private enum CounterIntent {
    case increment
}

private enum CounterEffect: Equatable {
    case incremented
}

@MainActor
struct MviViewModelTests {
    @Test
    func onIntent_updatesState() {
        let viewModel = CounterViewModel()

        viewModel.onIntent(.increment)

        #expect(viewModel.state == 1)
    }

    @Test
    func effect_isDeliveredOnce() {
        let viewModel = CounterViewModel()

        viewModel.sendEffect(.incremented)

        #expect(viewModel.consumeEffects() == [.incremented])
        #expect(viewModel.consumeEffects().isEmpty)
    }

    @Test
    func effect_sentBeforeObserving_isNotLost() {
        let viewModel = CounterViewModel()

        viewModel.sendEffect(.incremented)

        #expect(viewModel.pendingEffects == [.incremented])
        #expect(viewModel.consumeEffects() == [.incremented])
    }
}
