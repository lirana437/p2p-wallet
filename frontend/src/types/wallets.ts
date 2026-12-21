export type Currency = 'ILS' |  'USD' | 'EUR'
export type TransferStatus = 'PENDING' | 'COMPLETED' | 'FAILED'
export type EntryType = 'DEBIT' | 'CREDIT'

export interface DepositRequest{
    targetWalletId:number
    amount:number
    currency:Currency
}

export interface CreateTransferRequest{
    sourceWalletId:number
    targetWalletId:number
    amount:number
    currency:Currency
}

export interface WalletResponse{
    id:number
    userId:number
    currency:Currency
    balance:number
    createdAt:string
}

export interface CreateWalletRequest{
    userId:number
    currency:Currency
}

export interface TransferResponse{
    id:number
    sourceWalletId:number
    targetWalletId:number
    amount:number
    currency:Currency
    receivedAmount:number
    targetCurrency:Currency
    exchangeRate:number
    status:TransferStatus
    createdAt:string
}

export interface LedgerEntryResponse{
    id:number
    walletId:number
    transferId:number
    amount:number
    exchangeRate:number
    entryType:EntryType
    createdAt:string
}