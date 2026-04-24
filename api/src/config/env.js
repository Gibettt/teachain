import dotenv from "dotenv";

dotenv.config();

export const RPC_URL = process.env.RPC_URL;
export const CONTRACT_ADDRESS = process.env.CONTRACT_ADDRESS;
export const PRIVATE_KEY = process.env.PRIVATE_KEY;

// ROLE WALLET
export const PLUCKING_ADDRESS = process.env.PLUCKING_ADDRESS;
export const PLUCKING_PK = process.env.PLUCKING_PK;

export const WITHERING_ADDRESS = process.env.WITHERING_ADDRESS;
export const WITHERING_PK = process.env.WITHERING_PK;

export const ROLLING_ADDRESS = process.env.ROLLING_ADDRESS;
export const ROLLING_PK = process.env.ROLLING_PK;

export const WRAPPING_HEAPING_ADDRESS = process.env.WRAPPING_HEAPING_ADDRESS;
export const WRAPPING_HEAPING_PK = process.env.WRAPPING_HEAPING_PK;

export const PARTIAL_OXIDATION_ADDRESS = process.env.PARTIAL_OXIDATION_ADDRESS;
export const PARTIAL_OXIDATION_PK = process.env.PARTIAL_OXIDATION_PK;

export const OXIDATION_ADDRESS = process.env.OXIDATION_ADDRESS;
export const OXIDATION_PK = process.env.OXIDATION_PK;

export const FERMENTATION_ADDRESS = process.env.FERMENTATION_ADDRESS;
export const FERMENTATION_PK = process.env.FERMENTATION_PK;

export const DRYING_ADDRESS = process.env.DRYING_ADDRESS;
export const DRYING_PK = process.env.DRYING_PK;

export const ROASTING_ADDRESS = process.env.ROASTING_ADDRESS;
export const ROASTING_PK = process.env.ROASTING_PK;

export const AGING_ADDRESS = process.env.AGING_ADDRESS;
export const AGING_PK = process.env.AGING_PK;

export const PRESSING_ADDRESS = process.env.PRESSING_ADDRESS;
export const PRESSING_PK = process.env.PRESSING_PK;

export const PACKING_ADDRESS = process.env.PACKING_ADDRESS;
export const PACKING_PK = process.env.PACKING_PK;

// optional: warning kalau kosong
if (!RPC_URL) console.warn("RPC_URL tidak di-set di .env");
if (!CONTRACT_ADDRESS) console.warn("CONTRACT_ADDRESS tidak di-set di .env");
if (!PRIVATE_KEY) console.warn("PRIVATE_KEY tidak di-set di .env");

if (!PLUCKING_ADDRESS || !PLUCKING_PK) {
    console.warn("PLUCKING_* belum lengkap di .env");
}
if (!WITHERING_ADDRESS || !WITHERING_PK) {
    console.warn("WITHERING_* belum lengkap di .env");
}
if (!ROLLING_ADDRESS || !ROLLING_PK) {
    console.warn("ROLLING_* belum lengkap di .env");
}
