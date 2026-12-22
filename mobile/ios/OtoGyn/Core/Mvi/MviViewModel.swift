import Observation

@MainActor
@Observable
class MviViewModel<State, Intent, Effect> {
    private(set) var state: State
    private(set) var pendingEffects: [Effect]

    init(initialState: State) {
        self.state = initialState
        self.pendingEffects = []
    }

    func onIntent(_ intent: Intent) {
        preconditionFailure("MviViewModel subclasses must override onIntent(_:).")
    }

    func setState(_ reduce: (inout State) -> Void) {
        reduce(&state)
    }

    func sendEffect(_ effect: Effect) {
        pendingEffects.append(effect)
    }

    @discardableResult
    func consumeEffects() -> [Effect] {
        let effects = pendingEffects
        pendingEffects.removeAll()
        return effects
    }
}
