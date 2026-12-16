export type Role = 'BUYER' | 'SELLER' | 'MECHANIC' | 'ADMIN';
export type SaleType = 'AUCTION' | 'FIXED_PRICE';
export type ListingStatus = 'DRAFT' | 'PENDING_REVIEW' | 'LIVE' | 'SOLD' | 'CLOSED';
export type MediaType = 'PHOTO' | 'COLD_START_VIDEO' | 'WALKAROUND_VIDEO' | 'DOCUMENT';
export type AuctionStatus = 'SCHEDULED' | 'LIVE' | 'ENDED_SOLD' | 'ENDED_NO_SALE';
export type OfferStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'COUNTERED' | 'EXPIRED' | 'WITHDRAWN';
export type BookingStatus =
  | 'PRICE_AGREED'
  | 'BOOKING_FEE_PAID'
  | 'MECHANIC_ASSIGNED'
  | 'INSPECTION_LIVE'
  | 'VERDICT_GREEN'
  | 'VERDICT_YELLOW'
  | 'VERDICT_RED'
  | 'COMPLETED'
  | 'WALK_AWAY'
  | 'CANCELLED_SELLER_FLAGGED';
export type InspectionVerdict = 'GREEN' | 'YELLOW' | 'RED';
export type CheckStatus = 'PASS' | 'WARN' | 'FAIL';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PagedResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface AuthSession {
  authenticated: boolean;
  user: UserProfile | null;
}

export interface UserProfile {
  id: number;
  keycloakSub: string;
  fullName: string;
  email: string;
  phone: string | null;
  role: Role;
  city: string;
  verified: boolean;
}

export interface VerificationBadges {
  listingId: number;
  rcVerified: boolean;
  hypothecated: boolean;
  financerName: string | null;
  blacklisted: boolean;
  insuranceActive: boolean;
  pucActive: boolean;
  pendingChallanCount: number;
  pendingChallanTotal: number;
  sourceType: string | null;
  fetchedAt: string | null;
}

export interface AuctionSnapshot {
  auctionId: number;
  status: AuctionStatus;
  startingPrice: number;
  currentHighBid: number | null;
  endsAt: string;
}

export interface ListingSummary {
  id: number;
  saleType: SaleType;
  brand: string;
  model: string;
  variant: string | null;
  modelYear: number;
  displacementCc: number;
  odometerKm: number;
  ownerCount: number;
  city: string;
  registrationState: string;
  hasHypothecation: boolean;
  askingPrice: number;
  status: ListingStatus;
  coverImageUrl: string | null;
  verificationBadges: VerificationBadges;
  auction: AuctionSnapshot | null;
  createdAt: string;
}

export interface MediaItem {
  id: number;
  mediaType: MediaType;
  url: string;
  sortOrder: number;
}

export interface CommentItem {
  id: number;
  listingId: number;
  authorId: number;
  authorName: string;
  authorRole: Role;
  parentId: number | null;
  body: string;
  createdAt: string;
}

export interface ListingDetail {
  id: number;
  saleType: SaleType;
  brand: string;
  model: string;
  variant: string | null;
  modelYear: number;
  displacementCc: number;
  odometerKm: number;
  ownerCount: number;
  city: string;
  registrationState: string;
  hasHypothecation: boolean;
  declaredFlaws: string | null;
  modsSummary: string | null;
  askingPrice: number;
  status: ListingStatus;
  seller: {
    id: number;
    fullName: string;
    city: string;
    verified: boolean;
  };
  media: MediaItem[];
  verificationBadges: VerificationBadges;
  auction: AuctionSnapshot | null;
  comments: CommentItem[];
  createdAt: string;
  serverTimeUtc: string;
}

export interface AuctionDetail {
  id: number;
  listingId: number;
  status: AuctionStatus;
  startingPrice: number;
  reserveMet: boolean;
  currentHighBid: number | null;
  highBidderId: number | null;
  highBidderName: string | null;
  minIncrement: number;
  nextMinimumBid: number;
  startsAt: string;
  endsAt: string;
  originalEndsAt: string;
  extensionCount: number;
  bidCount: number;
  serverTimeUtc: string;
}

export interface BidItem {
  id: number;
  auctionId: number;
  bidderId: number;
  bidderName: string;
  amount: number;
  placedAt: string;
  winning: boolean;
  serverTimeUtc: string;
}

export interface BidPlacedEvent {
  auctionId: number;
  bidId: number;
  bidderId: number;
  bidderName: string;
  amount: number;
  nextMinimumBid: number;
  reserveMet: boolean;
  placedAt: string;
  endsAt: string;
  extensionCount: number;
  softCloseExtended: boolean;
  serverTimeUtc: string;
}

export interface OfferItem {
  id: number;
  listingId: number;
  buyerId: number;
  buyerName: string;
  offerAmount: number;
  message: string | null;
  status: OfferStatus;
  expiresAt: string;
  createdAt: string;
  updatedAt: string;
}

export interface StartVerificationResponse {
  listingId: number;
  oauthState: string;
  authorizationUrl: string;
  consentedAt: string;
}

export interface MechanicProfile {
  id: number;
  userId: number;
  fullName: string;
  serviceCity: string;
  specialization: string;
  rating: number;
  completedInspections: number;
  available: boolean;
}

export interface BookingItem {
  id: number;
  listingId: number;
  listingTitle: string;
  buyerId: number;
  buyerName: string;
  sellerId: number;
  sellerName: string;
  mechanicProfileId: number | null;
  mechanicName: string | null;
  agreedPrice: number;
  bookingFee: number;
  adjustedPayableAmount: number;
  meetupAddress: string;
  scheduledAt: string;
  status: BookingStatus;
  createdAt: string;
}

export interface ChecklistTemplate {
  id: number;
  category: string;
  itemName: string;
  critical: boolean;
  sortOrder: number;
}

export interface InspectionReport {
  id: number;
  bookingId: number;
  engineScore: number;
  frameScore: number;
  electricalScore: number;
  rcChassisMatched: boolean;
  odoTamperFlag: boolean;
  pendingChallans: number;
  repairDeduction: number;
  originalAgreedPrice: number;
  adjustedPayableAmount: number;
  verdict: InspectionVerdict;
  mechanicNotes: string | null;
  completedAt: string;
  items: Array<{
    id: number;
    category: string;
    itemName: string;
    checkStatus: CheckStatus;
    repairEstimate: number;
    photoUrl: string | null;
    notes: string | null;
  }>;
}

export interface MechanicDossier {
  bookingId: number;
  listingId: number;
  regNumber: string;
  chassisNumber: string;
  engineNumber: string;
  rcOwnerName: string;
  financerName: string | null;
  rcVerified: boolean;
  hypothecated: boolean;
  blacklisted: boolean;
  insuranceActive: boolean;
  pucActive: boolean;
  pendingChallanCount: number;
  pendingChallanTotal: number;
  sourceType: string;
  fetchedAt: string;
  challans: Array<{
    challanNumber: string;
    offenseSummary: string;
    fineAmount: number;
    challanStatus: string;
    issuedAt: string;
  }>;
}

export interface MediaUploadResult {
  folder: string;
  filename: string;
  url: string;
  contentType: string;
  sizeBytes: number;
}
